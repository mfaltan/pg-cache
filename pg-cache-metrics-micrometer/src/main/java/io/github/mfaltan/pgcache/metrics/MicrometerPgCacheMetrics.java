package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MicrometerPgCacheMetrics implements PgCacheMetrics {

    private final MeterRegistry meterRegistry;
}
