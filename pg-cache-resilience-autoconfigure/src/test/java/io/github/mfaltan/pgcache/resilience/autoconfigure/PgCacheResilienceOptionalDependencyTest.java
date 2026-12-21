package io.github.mfaltan.pgcache.resilience.autoconfigure;

import io.github.mfaltan.pgcache.core.cache.PgCacheFactory;
import io.github.mfaltan.pgcache.core.config.CacheConfig;
import io.github.mfaltan.pgcache.core.config.datasource.DataSourceHolder;
import io.github.mfaltan.pgcache.core.store.PgCacheStore;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import io.github.mfaltan.pgcache.resilience.NoOpCacheResilienceFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class PgCacheResilienceOptionalDependencyTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PgCacheResilienceAutoConfiguration.class))
            .withUserConfiguration(TestBeans.class, CacheConfig.class)
            .withClassLoader(new FilteredClassLoader("io.github.resilience4j"));

    @Test
    void usesCoreNoOpFactoryWhenResilience4jIsAbsent() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(CacheResilienceFactory.class);
            assertThat(context.getBean(CacheResilienceFactory.class))
                    .isInstanceOf(NoOpCacheResilienceFactory.class);
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class TestBeans {

        @Bean
        PgCacheFactory testPgCacheFactory() {
            return mock(PgCacheFactory.class);
        }

        @Bean
        PgCacheStore testPgCacheStore() {
            return mock(PgCacheStore.class);
        }

        @Bean
        DataSourceHolder testDataSourceHolder() {
            return mock(DataSourceHolder.class);
        }
    }
}
