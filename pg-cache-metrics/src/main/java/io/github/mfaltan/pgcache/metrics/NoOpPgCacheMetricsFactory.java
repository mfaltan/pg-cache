package io.github.mfaltan.pgcache.metrics;

public class NoOpPgCacheMetricsFactory implements PgCacheMetricsFactory {

    /** {@inheritDoc} */
    @Override
    public PgCacheMetrics create(String cacheName) {
        return new NoOpPgCacheMetrics();
    }
}
