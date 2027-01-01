package io.github.mfaltan.pgcache.metrics.autoconfigure;

import io.github.mfaltan.pgcache.metrics.config.PgCacheMetricsEnabledConfiguration;
import io.github.mfaltan.pgcache.metrics.config.PgCacheMetricsDisabledConfiguration;
import io.github.mfaltan.pgcache.metrics.config.PgCacheMetricsUnavailableConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Imports metrics configurations and selects no-op or Micrometer beans.
 */
@AutoConfiguration(
        afterName = {
                "org.springframework.boot.micrometer.metrics.autoconfigure.MetricsAutoConfiguration",
                "org.springframework.boot.micrometer.metrics.autoconfigure.export.prometheus.PrometheusMetricsExportAutoConfiguration"
        },
        beforeName = "io.github.mfaltan.pgcache.core.autoconfigure.PgCacheCoreAutoConfiguration"
)
@Import({
        PgCacheMetricsDisabledConfiguration.class,
        PgCacheMetricsUnavailableConfiguration.class,
        PgCacheMetricsEnabledConfiguration.class
})
public class PgCacheMetricsAutoConfiguration {
}
