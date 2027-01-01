package io.github.mfaltan.pgcache.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerConfiguration;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerString;
import io.github.mfaltan.pgcache.metrics.NoOpPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import io.github.mfaltan.pgcache.resilience.NoOpCacheResilienceFactory;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Primary;

@SpringBootConfiguration
@ComponentScan(basePackages = {"io.github.mfaltan.pgcache.core"})
public class TestBootstrap {

    @Bean
    ObjectMapper objectMapper() {
        return new ObjectMapper()
                .findAndRegisterModules();
    }

    @Bean
    @Primary
    PgCacheSerializerConfiguration testSerializerConfiguration(ObjectMapper objectMapper) {
        var serializer = new PgCacheSerializerString(objectMapper);
        return PgCacheSerializerConfiguration.builder()
                                             .serializerConfiguration("cache1", serializer)
                                             .build();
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
