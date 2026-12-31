package io.github.mfaltan.pgcache.metrics;

public class NoOpPgCacheMetrics implements PgCacheMetrics {

    @Override
    public void hit(int count) {
        // No-op: cache hit events are ignored.
    }

    @Override
    public void miss(int count) {
        // No-op: cache miss events are ignored.
    }

    @Override
    public void upsert(int count) {
        // No-op: cache upsert events are ignored.
    }

    @Override
    public void collision(int count) {
        // No-op: cache collision events are ignored.
    }

    @Override
    public void evict(int count) {
        // No-op: manual eviction events are ignored.
    }

    @Override
    public void evictExpired(int count) {
        // No-op: expired-entry eviction events are ignored.
    }

    @Override
    public void clear(int count) {
        // No-op: cache clear events are ignored.
    }

    @Override
    public void fail(int count) {
        // No-op: cache failure events are ignored.
    }
}
