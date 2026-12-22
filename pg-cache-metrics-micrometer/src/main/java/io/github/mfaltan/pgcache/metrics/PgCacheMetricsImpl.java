package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

public class PgCacheMetricsImpl implements PgCacheMetrics {

    protected static final String NAME = "pg.cache";
    protected static final String CACHE_TAG = "cache";
    protected static final String EVENT_TAG = "event";

    private final Counter hitCounter;
    private final Counter missCounter;
    private final Counter evictionCounter;
    private final Counter expiredEvictionCounter;
    private final Counter clearCounter;
    private final Counter failureCounter;

    public PgCacheMetricsImpl(String cacheName, MeterRegistry meterRegistry) {
        this.hitCounter = counter(meterRegistry, cacheName, Event.HIT);
        this.missCounter = counter(meterRegistry, cacheName, Event.MISS);
        this.evictionCounter = counter(meterRegistry, cacheName, Event.EVICT);
        this.expiredEvictionCounter = counter(meterRegistry, cacheName, Event.EVICT_EXPIRED);
        this.clearCounter = counter(meterRegistry, cacheName, Event.CLEAR);
        this.failureCounter = counter(meterRegistry, cacheName, Event.FAIL);
    }

    @Override
    public void evict(int removedCount) {
        if (removedCount > 0) {
            evictionCounter.increment(removedCount);
        }
    }

    @Override
    public void evictExpired(int removedCount) {
        if (removedCount > 0) {
            expiredEvictionCounter.increment(removedCount);
        }
    }

    @Override
    public void hit() {
        hitCounter.increment();
    }

    @Override
    public void miss() {
        missCounter.increment();
    }

    @Override
    public void clear() {
        clearCounter.increment();
    }

    @Override
    public void fail() {
        failureCounter.increment();
    }

    private static Counter counter(MeterRegistry registry, String cacheName, Event event) {
        return Counter.builder(NAME)
                .tag(CACHE_TAG, cacheName)
                .tag(EVENT_TAG, event.tagValue)
                .register(registry);
    }

    enum Event {
        HIT("hit"),
        MISS("miss"),
        EVICT("evict"),
        EVICT_EXPIRED("evictExpired"),
        CLEAR("clear"),
        FAIL("fail");

        private final String tagValue;

        Event(String tagValue) {
            this.tagValue = tagValue;
        }

        String tagValue() {
            return tagValue;
        }
    }
}
