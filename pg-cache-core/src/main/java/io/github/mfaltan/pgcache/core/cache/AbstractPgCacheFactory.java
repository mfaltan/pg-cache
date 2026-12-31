package io.github.mfaltan.pgcache.core.cache;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.batch.PgBatchService;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerConfiguration;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerPair;
import io.github.mfaltan.pgcache.core.serializer.PgCacheValueSerializer;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.resilience.CacheResilience;
import jakarta.annotation.Nonnull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;

import static io.github.mfaltan.pgcache.core.cache.PgCacheNoOp.Type.PERMANENTLY;

@RequiredArgsConstructor
@Slf4j
public abstract class AbstractPgCacheFactory {

    private final PgBatchService batchService;
    private final PgCacheStorage store;
    private final PgCacheExecutorHolder executorHolder;
    private final PgCacheKeySerializer defaultKeySerializer;
    private final PgCacheSerializerConfiguration serializerConfiguration;
    private final PgCacheProperties properties;

    /**
     * Creates a cache, using a no-op cache when the cache is disabled.
     *
     * @param name cache name
     * @param cacheResilience resilience strategy for cache operations
     * @return the cache instance
     */
    public PgCache createCache(String name, CacheResilience cacheResilience, PgCacheMetrics metrics) {
        boolean cacheDisabled = isCacheDisabled(name);

        if (cacheDisabled) {
            log.debug(Constants.MARKER, "Creating noOp cache [{}]", name);
            return new PgCacheNoOp(name, PERMANENTLY);
        } else {
            log.debug(Constants.MARKER, "Creating new cache [{}]", name);
            var cacheSerializerPair = getSerializerConfiguration(name);
            store.initCache(name);
            var keySerializer = cacheSerializerPair.keySerializer() != null
                    ? cacheSerializerPair.keySerializer()
                    : defaultKeySerializer;
            return createCache(name, batchService, store, executorHolder, cacheResilience, metrics, keySerializer,
                               cacheSerializerPair.valueSerializer(), properties);
        }
    }

    /**
     * Constructs the concrete cache implementation.
     *
     * @param name cache name
     * @param store backing store
     * @param cacheExecutorHolder executors used for asynchronous operations
     * @param cacheResilience resilience strategy
     * @param metrics per-cache metrics instance
     * @param keySerializer serializer for cache keys
     * @param valueSerializer serializer for cache values
     * @param properties cache configuration
     * @return the concrete cache
     */
    protected abstract PgCache createCache(String name,
                                           PgBatchService batchService,
                                           PgCacheStorage store,
                                           PgCacheExecutorHolder cacheExecutorHolder,
                                           CacheResilience cacheResilience,
                                           PgCacheMetrics metrics,
                                           PgCacheKeySerializer keySerializer,
                                           PgCacheValueSerializer<?> valueSerializer,
                                           PgCacheProperties properties);

    /**
     * Checks whether the named cache is disabled in the configuration.
     *
     * @param name cache name
     * @return {@code true} when the cache is disabled
     */
    protected @Nonnull Boolean isCacheDisabled(@NonNull String name) {
        return properties.getCaches()
                         .entrySet()
                         .stream()
                         .filter(entry -> entry.getKey().equals(name))
                         .map(entry -> entry.getValue().isDisabled())
                         .findFirst()
                         .orElse(false);
    }

    /**
     * Resolves the serializers configured for the named cache.
     *
     * @param name cache name
     * @return the configured serializers
     */
    protected PgCacheSerializerPair getSerializerConfiguration(String name) {
        return serializerConfiguration.getSerializerPair(name);
    }
}