package io.github.mfaltan.pgcache.core.store;

import io.github.mfaltan.pgcache.core.domain.PgBatchEvict;
import io.github.mfaltan.pgcache.core.domain.PgBatchRead;
import io.github.mfaltan.pgcache.core.domain.PgBatchStore;

public interface PgCacheStorage {

    /**
     * Creates the storage partition for a cache if it does not already exist.
     *
     * @param name cache name
     */
    void initCache(String name);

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

    void processRead(PgBatchRead pgBatch);

    void processStore(PgBatchStore pgBatch);

    void processEvict(PgBatchEvict pgBatch);
    /**
     * Removes up to the specified number of expired entries from a cache.
     *
     * @param limit maximum number of expired entries to remove
     * @param name cache name
     * @return number of rows removed
     */
    int evictExpired(int limit, String name);
}
