package io.github.mfaltan.pgcache.core.store;

import io.github.mfaltan.pgcache.core.domain.CacheEntry;

public interface PgCacheStore {

    /**
     * Creates the storage partition for a cache if it does not already exist.
     *
     * @param name cache name
     */
    void initCache(String name);

    /**
     * Stores a cache entry with its time-to-live.
     *
     * @param key normalized cache key
     * @param entry key and value data to store
     * @param ttlSeconds entry lifetime in seconds
     * @param name cache name
     */
    void put(Long key, CacheEntry entry, int ttlSeconds, String name);

    /**
     * Removes the entry for a key from a cache.
     *
     * @param key normalized cache key
     * @param name cache name
     * @return number of rows removed
     */
    int remove(Long key, String name);

    /**
     * Removes all entries from a cache.
     *
     * @param name cache name
     */
    void clear(String name);

    /**
     * Retrieves an unexpired entry from a cache.
     *
     * @param key normalized cache key
     * @param name cache name
     * @return the entry, or {@code null} if it is absent or expired
     */
    CacheEntry get(Long key, String name);

    /**
     * Removes up to the specified number of expired entries from a cache.
     *
     * @param limit maximum number of expired entries to remove
     * @param name cache name
     * @return number of rows removed
     */
    int evictExpired(int limit, String name);
}
