package io.github.mfaltan.pgcache.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PgCacheMetricsImplTest {

    private static final String CACHE_NAME = "products";

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final PgCacheMetricsImpl metrics = new PgCacheMetricsImpl(CACHE_NAME, registry);

    @AfterEach
    void closeRegistry() {
        registry.close();
    }

    @Test
    void records_each_event_and_adds_removed_row_counts_to_evictions() {
        metrics.hit(1);
        metrics.hit(1);
        metrics.miss(1);
        metrics.evict(3);
        metrics.evict(0);
        metrics.evictExpired(2);
        metrics.evictExpired(0);
        metrics.clear(1);
        metrics.fail(1);
        metrics.upsert(5);

        assertThat(counter(PgCacheMetricsImpl.Event.HIT)).isEqualTo(2);
        assertThat(counter(PgCacheMetricsImpl.Event.MISS)).isEqualTo(1);
        assertThat(counter(PgCacheMetricsImpl.Event.EVICT)).isEqualTo(3);
        assertThat(counter(PgCacheMetricsImpl.Event.EVICT_EXPIRED)).isEqualTo(2);
        assertThat(counter(PgCacheMetricsImpl.Event.CLEAR)).isEqualTo(1);
        assertThat(counter(PgCacheMetricsImpl.Event.FAIL)).isEqualTo(1);
        assertThat(counter(PgCacheMetricsImpl.Event.UPSERT)).isEqualTo(5);
    }

    @Test
    void tags_counters_by_cache_name_and_event() {
        var otherCacheMetrics = new PgCacheMetricsImpl("orders", registry);

        metrics.hit(1);
        otherCacheMetrics.hit(1);
        metrics.miss(1);

        assertThat(counter(PgCacheMetricsImpl.Event.HIT, CACHE_NAME)).isEqualTo(1);
        assertThat(counter(PgCacheMetricsImpl.Event.HIT, "orders")).isEqualTo(1);
        assertThat(counter(PgCacheMetricsImpl.Event.MISS, CACHE_NAME)).isEqualTo(1);
        assertThat(counter(PgCacheMetricsImpl.Event.MISS, "orders")).isZero();
    }

    @Test
    void factory_creates_metrics_instances_for_cache_names() {
        var factory = new PgCacheMetricsFactoryImpl(registry);

        var created = factory.create(CACHE_NAME);

        assertThat(created).isInstanceOf(PgCacheMetricsImpl.class);
    }

    @Test
    void ignores_non_positive_increment_counts() {
        metrics.hit(0);
        metrics.miss(0);
        metrics.upsert(0);
        metrics.collision(0);
        metrics.clear(0);
        metrics.fail(0);

        assertThat(counter(PgCacheMetricsImpl.Event.HIT)).isZero();
        assertThat(counter(PgCacheMetricsImpl.Event.MISS)).isZero();
        assertThat(counter(PgCacheMetricsImpl.Event.UPSERT)).isZero();
        assertThat(counter(PgCacheMetricsImpl.Event.COLLISION)).isZero();
        assertThat(counter(PgCacheMetricsImpl.Event.CLEAR)).isZero();
        assertThat(counter(PgCacheMetricsImpl.Event.FAIL)).isZero();
    }

    private double counter(PgCacheMetricsImpl.Event event) {
        return counter(event, CACHE_NAME);
    }

    private double counter(PgCacheMetricsImpl.Event event, String cacheName) {
        return registry.get(PgCacheMetricsImpl.NAME)
                .tag(PgCacheMetricsImpl.CACHE_TAG, cacheName)
                .tag(PgCacheMetricsImpl.EVENT_TAG, event.tagValue())
                .counter()
                .count();
    }
}
