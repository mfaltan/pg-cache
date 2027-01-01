package io.github.mfaltan.pgcache.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.core.PgCacheManager;
import io.github.mfaltan.pgcache.core.batch.PgBatchEvictService;
import io.github.mfaltan.pgcache.core.batch.PgBatchEvictServiceImpl;
import io.github.mfaltan.pgcache.core.batch.PgBatchReadService;
import io.github.mfaltan.pgcache.core.batch.PgBatchReadServiceImpl;
import io.github.mfaltan.pgcache.core.batch.PgBatchService;
import io.github.mfaltan.pgcache.core.batch.PgBatchServiceImpl;
import io.github.mfaltan.pgcache.core.batch.PgBatchStoreService;
import io.github.mfaltan.pgcache.core.batch.PgBatchStoreServiceImpl;
import io.github.mfaltan.pgcache.core.cache.PgCacheFactory;
import io.github.mfaltan.pgcache.core.cache.PgCacheFactoryImpl;
import io.github.mfaltan.pgcache.core.config.datasource.DataSourceHolder;
import io.github.mfaltan.pgcache.core.config.properties.PgCacheConfigurationProperties;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolderImpl;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializerDefault;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerConfiguration;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import io.github.mfaltan.pgcache.core.store.PgCacheStorageImpl;
import io.github.mfaltan.pgcache.core.util.CurrentDateTimeProvider;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PgCacheConfigurationProperties.class)
@Slf4j
public class CacheConfig {

    @Bean
    @ConditionalOnMissingBean
    CurrentDateTimeProvider currentDateTimeProvider() {
        log.info(Constants.MARKER, "Initializing pg cache default time provider");
        return LocalDateTime::now;
    }

    @Bean
    @ConditionalOnMissingBean
    PgCacheStorage pgCacheStorage(PgCacheConfigurationProperties properties,
                                  DataSourceHolder dataSourceHolder,
                                  CurrentDateTimeProvider currentDateTimeProvider) {

        log.info(Constants.MARKER, "Initializing pg cache store");
        var readDataSource = dataSourceHolder.getReadDataSource();
        var writeDataSource = dataSourceHolder.getWriteDataSource();
        var adminDataSource = dataSourceHolder.getAdminDataSource();
        return new PgCacheStorageImpl(readDataSource, writeDataSource, adminDataSource, currentDateTimeProvider, properties.getTableName());
    }

    @Bean
    @ConditionalOnMissingBean
    PgCacheSerializerConfiguration pgCacheSerializerConfiguration() {
        return PgCacheSerializerConfiguration.builder().build();
    }

    @Bean
    @ConditionalOnMissingBean(PgCacheKeySerializer.class)
    PgCacheKeySerializer pgCacheKeySerializerDefault(ObjectMapper objectMapper) {
        return new PgCacheKeySerializerDefault(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    PgCacheFactory pgCacheFactory(PgCacheExecutorHolder cacheExecutorHolder,
                                  PgBatchService batchService,
                                  PgCacheStorage pgCacheStorage,
                                  PgCacheKeySerializer pgCacheKeySerializerDefault,
                                  PgCacheSerializerConfiguration serializerConfigurations,
                                  PgCacheConfigurationProperties properties) {
        return new PgCacheFactoryImpl(batchService, pgCacheStorage, cacheExecutorHolder, pgCacheKeySerializerDefault,
                serializerConfigurations, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    PgBatchServiceImpl pgBatchService(PgBatchReadService pgBatchReadService,
                                      PgBatchStoreService pgBatchStoreService,
                                      PgBatchEvictService pgBatchEvictService) {
        return new PgBatchServiceImpl(pgBatchReadService, pgBatchStoreService, pgBatchEvictService);
    }

    @Bean
    @ConditionalOnMissingBean
    PgBatchReadService pgBatchReadService(PgCacheExecutorHolder cacheExecutorHolder,
                                          PgCacheStorage pgCacheStorage,
                                          PgCacheConfigurationProperties properties) {
        var executor = Executors.newSingleThreadExecutor();
        return new PgBatchReadServiceImpl(cacheExecutorHolder, executor, pgCacheStorage, properties.getAsync());
    }

    @Bean
    @ConditionalOnMissingBean
    PgBatchStoreService pgBatchStoreService(PgCacheExecutorHolder cacheExecutorHolder,
                                            PgCacheStorage pgCacheStorage,
                                            PgCacheConfigurationProperties properties) {
        var executor = Executors.newSingleThreadExecutor();
        return new PgBatchStoreServiceImpl(cacheExecutorHolder, executor, pgCacheStorage, properties.getAsync());
    }

    @Bean
    @ConditionalOnMissingBean
    PgBatchEvictService pgBatchEvictService(PgCacheExecutorHolder cacheExecutorHolder,
                                            PgCacheStorage pgCacheStorage,
                                            PgCacheConfigurationProperties properties) {
        var executor = Executors.newSingleThreadExecutor();
        return new PgBatchEvictServiceImpl(cacheExecutorHolder, executor, pgCacheStorage, properties.getAsync());
    }

    @Bean
    @ConditionalOnMissingBean
    PgCacheManager pgCacheManager(PgCacheFactory pgCacheFactory,
                                  CacheResilienceFactory cacheResilienceFactory,
                                  PgCacheMetricsFactory pgCacheMetricsFactory,
                                  PgCacheConfigurationProperties properties) {

        log.info(Constants.MARKER, "Initializing pg cache manager");

        return new PgCacheManager(pgCacheFactory, cacheResilienceFactory, pgCacheMetricsFactory, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    PgCacheExecutorHolder executorHolder(PgCacheConfigurationProperties properties) {
        log.info(Constants.MARKER, "Initializing pg cache executor holder");
        return new PgCacheExecutorHolderImpl(properties.getAsync());
    }
}
