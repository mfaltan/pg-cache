package io.github.mfaltan.pgcache.core;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.cache.PgCache;
import io.github.mfaltan.pgcache.core.cache.PgCacheFactory;
import io.github.mfaltan.pgcache.core.cache.PgCacheNoOp;
import io.github.mfaltan.pgcache.metrics.NoOpPgCacheMetrics;
import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import jakarta.annotation.Nonnull;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.github.mfaltan.pgcache.core.cache.PgCacheNoOp.Type.PERMANENTLY;
import static io.github.mfaltan.pgcache.core.cache.PgCacheNoOp.Type.TEMPORARILY;
import static java.util.Collections.unmodifiableSet;

/**
 * Spring CacheManager implementation that initializes configured pg-cache instances.
 */
@Slf4j
@RequiredArgsConstructor
public class PgCacheManager implements CacheManager {

    private final PgCacheFactory pgCacheFactory;
    private final CacheResilienceFactory cacheResilienceFactory;
    private final PgCacheMetricsFactory pgCacheMetricsFactory;
    private final PgCacheProperties properties;

    @Getter
    private Map<String, PgCache> caches;

    /** Initializes configured caches before the application starts accepting requests. */
    @PostConstruct
    public void init() {
        Map<String, PgCache> tmpCaches = new HashMap<>();
        properties.getCaches().forEach((name, cacheProperties) -> {
            if (cacheProperties.isDisabled()) {
                tmpCaches.put(name, new PgCacheNoOp(name, PERMANENTLY));
                return;
            }

            var cacheResilience = cacheResilienceFactory.create(name);
            var metrics = createMetrics(name);
            var cache = pgCacheFactory.createCache(name, cacheResilience, metrics);
            if (cache == null || cache instanceof PgCacheNoOp) {
                throw new IllegalStateException("Failed to initialize configured cache [" + name + "]");
            }
            tmpCaches.put(name, cache);
        });
        caches = Collections.unmodifiableMap(tmpCaches);
    }

    private PgCacheMetrics createMetrics(String cacheName) {
        try {
            var metrics = pgCacheMetricsFactory.create(cacheName);
            if (metrics == null) {
                throw new IllegalStateException("Metrics factory returned null");
            }
            return metrics;
        } catch (RuntimeException e) {
            log.warn(Constants.MARKER, "Failed to create metrics for cache [{}]; continuing with no-op metrics", cacheName, e);
            return new NoOpPgCacheMetrics();
        }
    }

    /**
     * Returns an initialized configured cache, or a no-op cache when the name is not configured.
     *
     * @param name cache name
     * @return the configured cache or a no-op cache
     */
    @Override
    public Cache getCache(@Nonnull String name) {
        var cache = getCaches().get(name);
        if (cache != null) {
            log.debug(Constants.MARKER, "Using configured cache [{}]", name);
            return cache;
        }
        log.warn(Constants.MARKER, "Cache [{}] is not configured; caching is disabled for this cache", name);
        return new PgCacheNoOp(name, TEMPORARILY);
    }

    /** {@inheritDoc} */
    @Override
    @Nonnull
    public Collection<String> getCacheNames() {
        var caches1 = getCaches();
        return unmodifiableSet(caches1.keySet());
    }

    /**
     * Evicts expired entries from configured caches when cleanup is enabled.
     */
    @Scheduled(cron = "${pg-cache.cleanup-cron:0 */30 * * * *}")
    public void cleanupJob() {
        MDC.put(properties.getTraceIdKey(), UUID.randomUUID().toString());
        try {
            if (!properties.isCleanupEnabled()) {
                log.debug(Constants.MARKER, "Cleanup job disabled");
                return;
            }
            var caches1 = getCaches();
            log.debug(Constants.MARKER, "About to execute cleanup job for caches [{}]", caches1.keySet());
            caches1.values().forEach(c -> c.evictExpired(properties.getCleanupLimit()));
        } finally {
            MDC.clear();
        }
    }
}
