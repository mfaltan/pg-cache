package io.github.mfaltan.pgcache.metrics;

/**
 * Creates metrics implementations for named caches.
 */
public interface PgCacheMetricsFactory {

    PgCacheMetrics create(String cacheName);
}
