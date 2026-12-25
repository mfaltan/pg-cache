package io.github.mfaltan.pgcache.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.core.PgCacheManager;
import io.github.mfaltan.pgcache.core.cache.PgCacheFactory;
import io.github.mfaltan.pgcache.core.cache.PgCacheFactoryImpl;
import io.github.mfaltan.pgcache.core.config.datasource.DataSourceHolder;
import io.github.mfaltan.pgcache.core.config.properties.PgCacheConfigurationProperties;
import io.github.mfaltan.pgcache.core.executor.CacheExecutorHolder;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.executor.PgCacheTaskDecorator;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializerDefault;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerConfiguration;
import io.github.mfaltan.pgcache.core.store.PgCacheStore;
import io.github.mfaltan.pgcache.core.store.PgCacheStoreImpl;
import io.github.mfaltan.pgcache.core.util.CurrentDateTimeProvider;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;

import java.time.LocalDateTime;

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
    PgCacheStore pgCacheStore(PgCacheConfigurationProperties properties,
                              DataSourceHolder dataSourceHolder,
                              CurrentDateTimeProvider currentDateTimeProvider) {

        log.info(Constants.MARKER, "Initializing pg cache store");
        var readDataSource = dataSourceHolder.getReadDataSource();
        var writeDataSource = dataSourceHolder.getWriteDataSource();
        var adminDataSource = dataSourceHolder.getAdminDataSource();
        return new PgCacheStoreImpl(readDataSource, writeDataSource, adminDataSource, currentDateTimeProvider, properties.getTableName());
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
    PgCacheFactory pgCacheFactory(CacheExecutorHolder cacheExecutorHolder,
                                  PgCacheStore pgCacheStore,
                                  PgCacheKeySerializer pgCacheKeySerializerDefault,
                                  PgCacheSerializerConfiguration serializerConfigurations,
                                  PgCacheConfigurationProperties properties) {
        return new PgCacheFactoryImpl(pgCacheStore, cacheExecutorHolder, pgCacheKeySerializerDefault,
                                      serializerConfigurations, properties);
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
    TaskDecorator pgCacheTaskDecorator() {
        log.info(Constants.MARKER, "Initializing pg cache task decorator");
        return new PgCacheTaskDecorator();
    }

    @Bean
    @ConditionalOnMissingBean
    CacheExecutorHolder executorHolder(PgCacheConfigurationProperties properties,
                                       @Qualifier("pgCacheTaskDecorator") TaskDecorator taskDecorator) {
        log.info(Constants.MARKER, "Initializing pg cache executor holder");
        return new PgCacheExecutorHolder(properties.getAsync(), taskDecorator);
    }
}
