package io.github.mfaltan.pgcache.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.metrics.NoOpPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import io.github.mfaltan.pgcache.resilience.NoOpCacheResilienceFactory;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

@SpringBootConfiguration
@ComponentScan(basePackages = {"io.github.mfaltan.pgcache.core"})
public class TestBootstrap {

    @Bean
    ObjectMapper objectMapper() {
        return new ObjectMapper()
                .findAndRegisterModules();
    }

    @Bean
    CacheResilienceFactory cacheResilienceFactory() {
        return new NoOpCacheResilienceFactory();
    }

    @Bean
    PgCacheMetricsFactory pgCacheMetricsFactory() {
        return new NoOpPgCacheMetricsFactory();
    }
}
