package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.MeterRegistry;

/**
 * Creates Micrometer-backed metrics for named caches.
 */
public class PgCacheMetricsFactoryImpl implements PgCacheMetricsFactory {

    private final MeterRegistry meterRegistry;

    /**
     * Creates a metrics factory using the supplied registry.
     *
     * @param meterRegistry registry used for cache counters
     */
    public PgCacheMetricsFactoryImpl(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /** {@inheritDoc} */
    @Override
    public PgCacheMetrics create(String cacheName) {
        return new PgCacheMetricsImpl(cacheName, meterRegistry);
    }
}
