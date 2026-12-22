package io.github.mfaltan.pgcache.metrics;

public interface PgCacheMetrics {

    /** Records a cache hit. */
    void hit();

    /** Records a cache miss. */
    void miss();

    /** Records a manual eviction and the number of entries removed. */
    void evict(int removedCount);

    /** Records expired-entry cleanup and the number of entries removed. */
    void evictExpired(int removedCount);

    /** Records a whole-cache clear. */
    void clear();

    /** Records a failed cache operation. */
    void fail();
}
