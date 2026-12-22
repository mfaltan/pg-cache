package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
public class MicrometerPgCacheMetrics implements PgCacheMetrics {

    private final String cacheName;
    private final MeterRegistry meterRegistry;

    @Override
    public void hit() {
        log.debug("Cache [{}] hit", cacheName);
    }

    @Override
    public void miss() {
        log.debug("Cache [{}] miss", cacheName);
    }

    @Override
    public void evict(int removedCount) {
        log.debug("Cache [{}] evicted [{}] entry(ies)", cacheName, removedCount);
    }

    @Override
    public void evictExpired(int removedCount) {
        log.debug("Cache [{}] evicted [{}] expired entry(ies)", cacheName, removedCount);
    }

    @Override
    public void clear() {
        log.debug("Cache [{}] cleared", cacheName);
    }

    @Override
    public void fail() {
        log.debug("Cache [{}] operation failed", cacheName);
    }
}
