package io.github.mfaltan.pgcache.core.cache;

import io.github.mfaltan.pgcache.resilience.CacheResilience;

public interface PgCacheFactory {

    /**
     * Creates a cache with the given name and resilience behavior.
     *
     * @param name cache name
     * @param cacheResilience resilience strategy to apply
     * @return the configured cache
     */
    PgCache createCache(String name, CacheResilience cacheResilience);
}
