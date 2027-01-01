package io.github.mfaltan.pgcache.resilience;

/**
 * Creates resilience strategies for named caches.
 */
public interface CacheResilienceFactory {

    /**
     * Creates the resilience strategy for a cache.
     *
     * @param cacheName cache name
     * @return cache-specific resilience strategy
     */
    CacheResilience create(String cacheName);
}
