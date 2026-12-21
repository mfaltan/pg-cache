package io.github.mfaltan.pgcache.resilience.autoconfigure;

import io.github.mfaltan.pgcache.resilience.config.PgCacheResilienceEnabledConfiguration;
import io.github.mfaltan.pgcache.resilience.config.PgCacheResiliencePropertyDisabledConfiguration;
import io.github.mfaltan.pgcache.resilience.config.PgCacheResilienceUnavailableConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

@AutoConfiguration(beforeName = "io.github.mfaltan.pgcache.core.autoconfigure.PgCacheCoreAutoConfiguration")
@Import({
        PgCacheResiliencePropertyDisabledConfiguration.class,
        PgCacheResilienceUnavailableConfiguration.class,
        PgCacheResilienceEnabledConfiguration.class
})
public class PgCacheResilienceAutoConfiguration {
}