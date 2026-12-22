package io.github.mfaltan.pgcache.metrics;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoOpPgCacheMetricsFactoryTest {

    private static final String CACHE_NAME = "cache-name";

    private final NoOpPgCacheMetricsFactory factory = new NoOpPgCacheMetricsFactory();

    @Test
    void should_create_new_no_op_metrics_instance() {
        // WHEN
        var result = factory.create(CACHE_NAME);

        // THEN
        assertThat(result).isInstanceOf(NoOpPgCacheMetrics.class);
    }

    @Test
    void should_create_new_instance_each_time() {
        // WHEN
        var first = factory.create(CACHE_NAME);
        var second = factory.create(CACHE_NAME);

        // THEN
        assertThat(first).isNotSameAs(second);
    }
}
