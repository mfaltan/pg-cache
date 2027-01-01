package io.github.mfaltan.pgcache.core.config.properties;

import io.github.mfaltan.pgcache.common.PgCacheProperties;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Spring-bound configuration properties for pg-cache.
 */
@ConfigurationProperties(prefix = "pg-cache")
@Getter
@Setter
public class PgCacheConfigurationProperties extends PgCacheProperties {

}