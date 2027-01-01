package io.github.mfaltan.pgcache.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerConfiguration;
import io.github.mfaltan.pgcache.example.Constants;
import io.github.mfaltan.pgcache.example.serializer.PgCacheSerializerListUuid;
import io.github.mfaltan.pgcache.example.serializer.PgCacheSerializerRequest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration(proxyBeanMethods = false)
public class CacheConfig {

    @Bean
    ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    @Primary
    CacheManager simpleCacheManager() {
        return new ConcurrentMapCacheManager(Constants.CACHE_3);
    }


    @Bean
    PgCacheSerializerConfiguration pgCacheSerializerConfiguration(ObjectMapper objectMapper) {

        var customKeySerializer = new PgCacheSerializerRequest(objectMapper);
        var customValueSerializer = new PgCacheSerializerListUuid(objectMapper);

        return PgCacheSerializerConfiguration.builder()
                                             .serializerConfiguration(Constants.CACHE_1, customValueSerializer)
                                             .serializerConfiguration(Constants.CACHE_2, customKeySerializer, customValueSerializer)
                                             .serializerConfiguration(Constants.CACHE_4, customValueSerializer)
                                             .build();
    }
}