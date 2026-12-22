package io.github.mfaltan.pgcache.metrics.autoconfigure;

import io.github.mfaltan.pgcache.metrics.MicrometerPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.NoOpPgCacheMetricsFactory;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class PgCacheMetricsConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner().withConfiguration(AutoConfigurations.of(PgCacheMetricsAutoConfiguration.class));

    @Test
    void uses_primary_no_op_factory_when_disabled_even_if_another_factory_exists() {
        contextRunner.withUserConfiguration(CustomMetricsFactoryConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(PgCacheMetricsFactory.class)).isInstanceOf(NoOpPgCacheMetricsFactory.class);
            assertThat(context.getBeanFactory().getBeanDefinition("pgCacheMetricsFactoryWhenPropertyDisabled").isPrimary()).isTrue();
        });
    }

    @Test
    void uses_no_op_factory_when_enabled_without_meter_registry() {
        contextRunner.withPropertyValues("pg-cache.metrics.enabled=true").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(PgCacheMetricsFactory.class);
            assertThat(context.getBean(PgCacheMetricsFactory.class)).isInstanceOf(NoOpPgCacheMetricsFactory.class);
        });
    }

    @Test
    void uses_no_op_factory_when_meter_registry_class_is_unavailable() {
        contextRunner.withPropertyValues("pg-cache.metrics.enabled=true").withClassLoader(new FilteredClassLoader(MeterRegistry.class)).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(PgCacheMetricsFactory.class);
            assertThat(context.getBean(PgCacheMetricsFactory.class)).isInstanceOf(NoOpPgCacheMetricsFactory.class);
        });
    }

    @Test
    void allows_custom_factory_when_enabled_without_meter_registry() {
        contextRunner.withPropertyValues("pg-cache.metrics.enabled=true").withUserConfiguration(CustomMetricsFactoryConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(PgCacheMetricsFactory.class)).isNotInstanceOf(NoOpPgCacheMetricsFactory.class);
        });
    }

    @Test
    void uses_micrometer_factory_when_enabled_with_meter_registry() {
        contextRunner.withPropertyValues("pg-cache.metrics.enabled=true").withUserConfiguration(MeterRegistryConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(PgCacheMetricsFactory.class)).isInstanceOf(MicrometerPgCacheMetricsFactory.class);
        });
    }

    @Test
    void allows_custom_factory_when_enabled_with_meter_registry() {
        contextRunner.withPropertyValues("pg-cache.metrics.enabled=true").withUserConfiguration(MeterRegistryConfiguration.class, CustomMetricsFactoryConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(PgCacheMetricsFactory.class)).isNotInstanceOf(MicrometerPgCacheMetricsFactory.class);
        });
    }
}

@Configuration(proxyBeanMethods = false)
class MeterRegistryConfiguration {

    @Bean
    MeterRegistry meterRegistry() {
        return mock(MeterRegistry.class);
    }
}

@Configuration(proxyBeanMethods = false)
class CustomMetricsFactoryConfiguration {

    @Bean
    PgCacheMetricsFactory customPgCacheMetricsFactory() {
        return mock(PgCacheMetricsFactory.class);
    }
}
