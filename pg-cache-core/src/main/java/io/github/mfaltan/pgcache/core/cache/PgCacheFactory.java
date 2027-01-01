package io.github.mfaltan.pgcache.core.cache;

import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.resilience.CacheResilience;

/**
 * Creates cache instances for the configured cache names.
 */
public interface PgCacheFactory {

    /**
     * Creates a cache with the given name, resilience behavior, and metrics.
     *
     * @param name cache name
     * @param cacheResilience resilience strategy to apply
     * @param metrics metrics instance for the cache
     * @return the configured cache
     */
    PgCache createCache(String name, CacheResilience cacheResilience, PgCacheMetrics metrics);
}
