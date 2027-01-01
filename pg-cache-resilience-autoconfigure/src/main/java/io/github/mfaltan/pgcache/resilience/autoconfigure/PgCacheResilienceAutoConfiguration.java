package io.github.mfaltan.pgcache.resilience.autoconfigure;

import io.github.mfaltan.pgcache.resilience.config.PgCacheResilienceEnabledConfiguration;
import io.github.mfaltan.pgcache.resilience.config.PgCacheResiliencePropertyDisabledConfiguration;
import io.github.mfaltan.pgcache.resilience.config.PgCacheResilienceUnavailableConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Imports resilience configurations and selects no-op or Resilience4j beans.
 */
@AutoConfiguration(beforeName = "io.github.mfaltan.pgcache.core.autoconfigure.PgCacheCoreAutoConfiguration")
@Import({
        PgCacheResiliencePropertyDisabledConfiguration.class,
        PgCacheResilienceUnavailableConfiguration.class,
        PgCacheResilienceEnabledConfiguration.class
})
public class PgCacheResilienceAutoConfiguration {
}