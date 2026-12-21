package io.github.mfaltan.pgcache.resilience.config;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import io.github.mfaltan.pgcache.resilience.NoOpCacheResilienceFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "pg-cache.resilience", name = "enabled", havingValue = "false", matchIfMissing = true)
@Slf4j
public class PgCacheResiliencePropertyDisabledConfiguration {

    @Bean
    @Primary
    CacheResilienceFactory pgCacheResilienceFactoryWhenPropertyDisabled() {
        log.info(Constants.MARKER,
                "Pg-cache resilience disabled because pg-cache.resilience.enabled is not true; using no-op resilience");
        return new NoOpCacheResilienceFactory();
    }
}
