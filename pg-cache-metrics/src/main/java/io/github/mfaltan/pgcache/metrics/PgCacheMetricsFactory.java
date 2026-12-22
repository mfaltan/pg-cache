package io.github.mfaltan.pgcache.metrics;

public interface PgCacheMetricsFactory {

    PgCacheMetrics create(String cacheName);
}
