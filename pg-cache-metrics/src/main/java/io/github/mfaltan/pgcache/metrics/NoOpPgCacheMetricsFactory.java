package io.github.mfaltan.pgcache.metrics;

/**
 * Creates no-op cache metrics implementations.
 */
public class NoOpPgCacheMetricsFactory implements PgCacheMetricsFactory {

    /** {@inheritDoc} */
    @Override
    public PgCacheMetrics create(String cacheName) {
        return new NoOpPgCacheMetrics();
    }
}
