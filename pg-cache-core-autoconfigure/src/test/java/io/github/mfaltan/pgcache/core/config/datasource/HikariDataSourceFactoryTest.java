package io.github.mfaltan.pgcache.core.config.datasource;

import com.zaxxer.hikari.HikariConfig;
import io.github.mfaltan.pgcache.common.PgCacheProperties.DataSourceProperties;
import io.github.mfaltan.pgcache.core.config.properties.PgCacheConfigurationProperties;
import io.github.mfaltan.pgcache.core.config.properties.SpringDataSourceProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class HikariDataSourceFactoryTest {

    @Test
    void addsConfiguredDriverPropertiesWithoutFactoryDefaults() {
        DataSourceProperties props = new DataSourceProperties();
        props.setUrl("jdbc:postgresql://localhost/cache");
        props.getDataSourceProperties().put("prepareThreshold", "1");
        props.getDataSourceProperties().put("customDriverOption", "enabled");

        HikariConfig config = HikariDataSourceFactory.createConfig(props);

        assertThat(config.getDataSourceProperties().getProperty("prepareThreshold")).isEqualTo("1");
        assertThat(config.getDataSourceProperties().getProperty("customDriverOption")).isEqualTo("enabled");

        DataSourceProperties emptyProps = new DataSourceProperties();
        emptyProps.setUrl("jdbc:postgresql://localhost/cache");
        HikariConfig emptyConfig = HikariDataSourceFactory.createConfig(emptyProps);

        assertThat(emptyConfig.getDataSourceProperties())
                .doesNotContainKeys("prepareThreshold", "preparedStatementCacheQueries",
                        "preparedStatementCacheSizeMiB", "reWriteBatchedInserts");
    }

    @Test
    void preservesDriverPropertiesWhenReadConnectionInheritsFromSpring() {
        PgCacheConfigurationProperties properties = new PgCacheConfigurationProperties();
        DataSourceProperties readProps = properties.getDataSource();
        readProps.getDataSourceProperties().put("prepareThreshold", "1");

        SpringDataSourceProperties springProps = new SpringDataSourceProperties();
        springProps.setUrl("jdbc:postgresql://localhost/cache");
        DataSourceHolder holder = new DataSourceHolder(properties, springProps);

        DataSourceProperties inheritedProps = holder.createSpringDataSourceProperties(readProps);

        assertThat(inheritedProps.getUrl()).isEqualTo("jdbc:postgresql://localhost/cache");
        assertThat(inheritedProps.getDataSourceProperties()).containsEntry("prepareThreshold", "1");
    }

    @Test
    void keepsDriverPropertiesIndependentBetweenDatasourceRoles() {
        DataSourceProperties readProps = new DataSourceProperties();
        readProps.setUrl("jdbc:postgresql://localhost/cache");
        readProps.getDataSourceProperties().put("prepareThreshold", "1");

        DataSourceProperties writeProps = new DataSourceProperties();
        writeProps.setUrl("jdbc:postgresql://localhost/cache");
        writeProps.getDataSourceProperties().put("reWriteBatchedInserts", "true");

        HikariConfig readConfig = HikariDataSourceFactory.createConfig(readProps);
        HikariConfig writeConfig = HikariDataSourceFactory.createConfig(writeProps);

        assertThat(readConfig.getDataSourceProperties().getProperty("prepareThreshold")).isEqualTo("1");
        assertThat(readConfig.getDataSourceProperties().getProperty("reWriteBatchedInserts")).isNull();
        assertThat(writeConfig.getDataSourceProperties().getProperty("reWriteBatchedInserts")).isEqualTo("true");
        assertThat(writeConfig.getDataSourceProperties().getProperty("prepareThreshold")).isNull();
    }

    @Test
    void bindsCaseSensitiveDriverPropertiesIndependentlyByRole() {
        new ApplicationContextRunner()
                .withUserConfiguration(DataSourcePropertiesConfiguration.class)
                .withPropertyValues(
                        "pg-cache.datasource.data-source-properties[prepareThreshold]=1",
                        "pg-cache.write-datasource.data-source-properties[reWriteBatchedInserts]=true",
                        "pg-cache.admin-datasource.data-source-properties[preparedStatementCacheSizeMiB]=5")
                .run(context -> {
                    PgCacheConfigurationProperties properties =
                            context.getBean(PgCacheConfigurationProperties.class);

                    assertThat(properties.getDataSource().getDataSourceProperties())
                            .containsEntry("prepareThreshold", "1");
                    assertThat(properties.getWriteDataSource().getDataSourceProperties())
                            .containsEntry("reWriteBatchedInserts", "true");
                    assertThat(properties.getAdminDatasource().getDataSourceProperties())
                            .containsEntry("preparedStatementCacheSizeMiB", "5");
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(PgCacheConfigurationProperties.class)
    static class DataSourcePropertiesConfiguration {
    }
}
