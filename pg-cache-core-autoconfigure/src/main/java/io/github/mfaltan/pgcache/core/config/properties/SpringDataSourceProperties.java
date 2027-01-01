package io.github.mfaltan.pgcache.core.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Spring DataSource properties used as defaults for pg-cache data sources.
 */
@ConfigurationProperties(prefix = "spring.datasource")
@Getter
@Setter
public class SpringDataSourceProperties {
    private String url;
    private String username;
    private String password;
    private String driverClassName;
}
