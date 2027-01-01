package io.github.mfaltan.pgcache.perftest.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.github.mfaltan.pgcache.core.PgCacheManager;
import io.github.mfaltan.pgcache.core.cache.PgCacheFactory;
import io.github.mfaltan.pgcache.core.config.properties.PgCacheConfigurationProperties;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerConfiguration;
import io.github.mfaltan.pgcache.core.serializer.PgCacheValueSerializer;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static io.github.mfaltan.pgcache.perftest.Constants.CACHE_1;

@Configuration(proxyBeanMethods = false)
public class PgCacheConfig {

    @Bean
    ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    PgCacheSerializerConfiguration pgCacheSerializerConfiguration(ObjectMapper objectMapper) {
        var uuidListType = objectMapper.getTypeFactory().constructCollectionType(List.class, UUID.class);
        PgCacheKeySerializer keySerializer = key -> serialize(objectMapper, key);
        PgCacheValueSerializer<List<UUID>> valueSerializer = new PgCacheValueSerializer<>() {
            @Override
            public byte[] serializeValue(List<UUID> value) {
                return serialize(objectMapper, value);
            }

            @Override
            public List<UUID> deserialize(byte[] bytes) {
                try {
                    return objectMapper.readValue(bytes, uuidListType);
                } catch (IOException e) {
                    throw new IllegalStateException("Could not deserialize cached UUID list", e);
                }
            }
        };
        return PgCacheSerializerConfiguration.builder()
                                             .serializerConfiguration(CACHE_1, keySerializer, valueSerializer)
                                             .build();
    }

    @Bean
    @Primary
    PgCacheManager pgCacheManager(PgCacheFactory pgCacheFactory,
                                  CacheResilienceFactory cacheResilienceFactory,
                                  PgCacheMetricsFactory pgCacheMetricsFactory,
                                  PgCacheConfigurationProperties properties) {

        return new PgCacheManager(pgCacheFactory, cacheResilienceFactory, pgCacheMetricsFactory, properties);
    }

    private static byte[] serialize(ObjectMapper objectMapper, Object value) {
        try {
            return objectMapper.writeValueAsBytes(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize cache data", e);
        }
    }
}