package io.github.mfaltan.pgcache.resilience.autoconfigure;

import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import io.github.mfaltan.pgcache.resilience.NoOpCacheResilienceFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class PgCacheResilienceConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner().withConfiguration(AutoConfigurations.of(PgCacheResilienceAutoConfiguration.class));

    @Test
    void usesPrimaryNoOpFactoryWhenNotEnabledEvenIfAnotherFactoryExists() {
        contextRunner.withUserConfiguration(CustomFactoryTestConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(CacheResilienceFactory.class)).isInstanceOf(NoOpCacheResilienceFactory.class);
            assertThat(context.getBeanFactory().getBeanDefinition("pgCacheResilienceFactoryWhenPropertyDisabled").isPrimary()).isTrue();
        });
    }
}

@Configuration(proxyBeanMethods = false)
class CustomFactoryTestConfiguration {

    @Bean
    CacheResilienceFactory customCacheResilienceFactory() {
        return mock(CacheResilienceFactory.class);
    }
}
