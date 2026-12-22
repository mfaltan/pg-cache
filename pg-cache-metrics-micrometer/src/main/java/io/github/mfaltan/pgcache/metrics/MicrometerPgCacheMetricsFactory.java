package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MicrometerPgCacheMetricsFactory implements PgCacheMetricsFactory {

    private final MeterRegistry meterRegistry;

    /** {@inheritDoc} */
    @Override
    public PgCacheMetrics create(String cacheName) {
        return new MicrometerPgCacheMetrics(cacheName, meterRegistry);
    }
}
