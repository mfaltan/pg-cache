package io.github.mfaltan.pgcache.metrics.config;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.metrics.MicrometerPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.NoOpPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "pg-cache.metrics", name = "enabled", havingValue = "true")
@ConditionalOnClass(name = "io.micrometer.core.instrument.MeterRegistry")
@Slf4j
public class PgCacheMetricsEnabledConfiguration {

    @Bean
    @ConditionalOnMissingBean
    PgCacheMetricsFactory pgCacheMetricsFactory(ObjectProvider<MeterRegistry> meterRegistryProvider) {

        MeterRegistry meterRegistry = meterRegistryProvider.getIfAvailable();

        if (meterRegistry != null) {
            log.info(Constants.MARKER, "Pg-cache Micrometer integration enabled");
            return new MicrometerPgCacheMetricsFactory(meterRegistry);
        }

        log.warn(Constants.MARKER, "MeterRegistry bean is not available; using no-op pg-cache metrics");

        return new NoOpPgCacheMetricsFactory();
    }
}
