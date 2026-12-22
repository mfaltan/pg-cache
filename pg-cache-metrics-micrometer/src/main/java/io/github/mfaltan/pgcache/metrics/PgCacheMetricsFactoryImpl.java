package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.MeterRegistry;

public class PgCacheMetricsFactoryImpl implements PgCacheMetricsFactory {

    private final MeterRegistry meterRegistry;

    public PgCacheMetricsFactoryImpl(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /** {@inheritDoc} */
    @Override
    public PgCacheMetrics create(String cacheName) {
        return new PgCacheMetricsImpl(cacheName, meterRegistry);
    }
}
