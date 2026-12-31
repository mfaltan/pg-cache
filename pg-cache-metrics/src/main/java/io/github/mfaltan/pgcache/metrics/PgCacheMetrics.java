package io.github.mfaltan.pgcache.metrics;

public interface PgCacheMetrics {

    /**
     * Records a cache hit.
     */
    void hit(int count);

    /**
     * Records a cache miss.
     */
    void miss(int count);

    /**
     * Records a cache upsert.
     */
    void upsert(int count);

    /**
     * Records a cache collision.
     */
    void collision(int count);

    /**
     * Records a manual eviction and the number of entries removed.
     */
    void evict(int count);

    /**
     * Records expired-entry cleanup and the number of entries removed.
     */
    void evictExpired(int count);

    /**
     * Records a whole-cache clear.
     */
    void clear(int count);

    /**
     * Records a failed cache operation.
     */
    void fail(int count);
}
