package io.github.mfaltan.pgcache.metrics.config;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.metrics.NoOpPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "pg-cache.metrics", name = "enabled", havingValue = "true")
@ConditionalOnMissingClass("io.micrometer.core.instrument.MeterRegistry")
@Slf4j
public class PgCacheMetricsUnavailableConfiguration {

    @Bean
    @ConditionalOnMissingBean
    PgCacheMetricsFactory pgCacheMetricsFactoryWithoutMeterRegistry() {
        log.warn(Constants.MARKER, "MeterRegistry is not on the classpath; using no-op pg-cache metrics");
        return new NoOpPgCacheMetricsFactory();
    }
}
