package io.github.mfaltan.pgcache.metrics;

/**
 * Metrics implementation that deliberately discards all cache events.
 */
public class NoOpPgCacheMetrics implements PgCacheMetrics {

    /**
     * {@inheritDoc}
     */
    @Override
    public void hit(int count) {
        // No-op: cache hit events are ignored.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void miss(int count) {
        // No-op: cache miss events are ignored.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void upsert(int count) {
        // No-op: cache upsert events are ignored.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void collision(int count) {
        // No-op: cache collision events are ignored.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evict(int count) {
        // No-op: manual eviction events are ignored.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evictExpired(int count) {
        // No-op: expired-entry eviction events are ignored.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clear(int count) {
        // No-op: cache clear events are ignored.
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void fail(int count) {
        // No-op: cache failure events are ignored.
    }
}
