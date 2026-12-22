package io.github.mfaltan.pgcache.metrics.config;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.metrics.NoOpPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "pg-cache.metrics", name = "enabled", havingValue = "false", matchIfMissing = true)
@Slf4j
public class PgCacheMetricsDisabledConfiguration {

    @Bean
    @Primary
    PgCacheMetricsFactory pgCacheMetricsFactoryWhenPropertyDisabled() {
        log.info(Constants.MARKER, "Pg-cache metrics disabled because pg-cache.metrics.enabled is not true; using no-op metrics");
        return new NoOpPgCacheMetricsFactory();
    }
}
