package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Micrometer implementation of cache metrics.
 *
 * <p>Counters are registered under {@value #NAME} with {@value #CACHE_TAG} and
 * {@value #EVENT_TAG} tags.</p>
 */
public class PgCacheMetricsImpl implements PgCacheMetrics {

    protected static final String NAME = "pg.cache";
    protected static final String CACHE_TAG = "cache";
    protected static final String EVENT_TAG = "event";

    private final Counter hitCounter;
    private final Counter missCounter;
    private final Counter upsertCounter;
    private final Counter collisionCounter;
    private final Counter evictionCounter;
    private final Counter expiredEvictionCounter;
    private final Counter clearCounter;
    private final Counter failureCounter;

    /**
     * Creates metrics counters for the named cache.
     *
     * @param cacheName cache name used in the cache tag
     * @param meterRegistry registry that receives the counters
     */
    public PgCacheMetricsImpl(String cacheName, MeterRegistry meterRegistry) {
        this.hitCounter = counter(meterRegistry, cacheName, Event.HIT);
        this.missCounter = counter(meterRegistry, cacheName, Event.MISS);
        this.upsertCounter = counter(meterRegistry, cacheName, Event.UPSERT);
        this.collisionCounter = counter(meterRegistry, cacheName, Event.COLLISION);
        this.evictionCounter = counter(meterRegistry, cacheName, Event.EVICT);
        this.expiredEvictionCounter = counter(meterRegistry, cacheName, Event.EVICT_EXPIRED);
        this.clearCounter = counter(meterRegistry, cacheName, Event.CLEAR);
        this.failureCounter = counter(meterRegistry, cacheName, Event.FAIL);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evict(int count) {
        if (count > 0) {
            evictionCounter.increment(count);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evictExpired(int count) {
        if (count > 0) {
            expiredEvictionCounter.increment(count);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void hit(int count) {
        increment(hitCounter, count);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void miss(int count) {
        increment(missCounter, count);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void upsert(int count) {
        increment(upsertCounter, count);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void collision(int count) {
        increment(collisionCounter, count);
    }

    @Override
    public void clear(int count) {
        increment(clearCounter, count);
    }

    @Override
    public void fail(int count) {
        increment(failureCounter, count);
    }

    private static void increment(Counter counter, int count) {
        if (count > 0) {
            counter.increment(count);
        }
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
        UPSERT("upsert"),
        COLLISION("collision"),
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
