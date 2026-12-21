package io.github.mfaltan.pgcache.resilience.config;

import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import io.github.mfaltan.pgcache.resilience.PgCacheResilienceFactory;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static io.github.mfaltan.pgcache.common.Constants.MARKER;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "pg-cache.resilience", name = "enabled", havingValue = "true")
@ConditionalOnClass(name = "io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry")
@Slf4j
public class PgCacheResilienceEnabledConfiguration {

    @Bean
    @ConditionalOnMissingBean
    CacheResilienceFactory pgCacheResilienceFactory(CircuitBreakerRegistry circuitBreakerRegistry, @Value("${pg-cache.resilience.prefix:pg-cache}") String prefix) {
        log.info(MARKER, "Pg-cache Resilience4j integration enabled");
        return new PgCacheResilienceFactory(circuitBreakerRegistry, prefix);
    }
}
