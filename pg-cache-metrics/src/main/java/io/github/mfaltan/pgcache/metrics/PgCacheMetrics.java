package io.github.mfaltan.pgcache.metrics;

public interface PgCacheMetrics {

    /**
     * Records a cache hit.
     *
     * @param count number of cache hits
     */
    void hit(int count);

    /**
     * Records a cache miss.
     *
     * @param count number of cache misses
     */
    void miss(int count);

    /**
     * Records a cache upsert.
     *
     * @param count number of entries inserted or updated
     */
    void upsert(int count);

    /**
     * Records a cache collision.
     *
     * @param count number of hash collisions detected
     */
    void collision(int count);

    /**
     * Records a manual eviction and the number of entries removed.
     *
     * @param count number of entries evicted
     */
    void evict(int count);

    /**
     * Records expired-entry cleanup and the number of entries removed.
     *
     * @param count number of expired entries evicted
     */
    void evictExpired(int count);

    /**
     * Records a whole-cache clear.
     *
     * @param count number of clear operations
     */
    void clear(int count);

    /**
     * Records a failed cache operation.
     *
     * @param count number of failed operations
     */
    void fail(int count);
}
