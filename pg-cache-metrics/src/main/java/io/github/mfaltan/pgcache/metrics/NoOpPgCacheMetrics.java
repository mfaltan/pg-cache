package io.github.mfaltan.pgcache.metrics;

public class NoOpPgCacheMetrics implements PgCacheMetrics {

    @Override
    public void hit() {
        // No-op: cache hit events are ignored.
    }

    @Override
    public void miss() {
        // No-op: cache miss events are ignored.
    }

    @Override
    public void evict(int removedCount) {
        // No-op: manual eviction events are ignored.
    }

    @Override
    public void evictExpired(int removedCount) {
        // No-op: expired-entry eviction events are ignored.
    }

    @Override
    public void clear() {
        // No-op: cache clear events are ignored.
    }

    @Override
    public void fail() {
        // No-op: cache failure events are ignored.
    }
}
