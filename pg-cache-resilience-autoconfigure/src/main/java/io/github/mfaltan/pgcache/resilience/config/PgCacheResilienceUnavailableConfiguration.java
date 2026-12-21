package io.github.mfaltan.pgcache.resilience.config;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import io.github.mfaltan.pgcache.resilience.NoOpCacheResilienceFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "pg-cache.resilience", name = "enabled", havingValue = "true")
@ConditionalOnMissingClass("io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry")
@Slf4j
public class PgCacheResilienceUnavailableConfiguration {

    @Bean
    @ConditionalOnMissingBean
    CacheResilienceFactory pgCacheResilienceFactoryWithoutResilience4j() {
        log.warn(Constants.MARKER, "CircuitBreakerRegistry is not on the classpath; using no-op pg-cache resilience");
        return new NoOpCacheResilienceFactory();
    }
}
