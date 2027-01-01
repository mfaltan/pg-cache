package io.github.mfaltan.pgcache.core.config.datasource;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mfaltan.pgcache.common.PgCacheProperties.DataSourceProperties;

import javax.sql.DataSource;

public class HikariDataSourceFactory {

    private HikariDataSourceFactory() {

    }

    /**
     * Creates a HikariCP data source from the supplied properties.
     *
     * @param props data source configuration
     * @return configured data source
     */
    public static DataSource create(DataSourceProperties props) {

        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(props.getUrl());
        config.setUsername(props.getUsername());
        config.setPassword(props.getPassword());
        config.setMinimumIdle(props.getMinimumIdle());
        config.setMaximumPoolSize(props.getMaximumPoolSize());
        config.setConnectionTimeout(props.getConnectionTimeoutMs());
        config.setIdleTimeout(props.getIdleTimeoutMs());
        config.setMaxLifetime(props.getMaxLifetimeMs());

        config.addDataSourceProperty("prepareThreshold", "1");
        config.addDataSourceProperty("preparedStatementCacheQueries", "256");
        config.addDataSourceProperty("preparedStatementCacheSizeMiB", "5");
        config.addDataSourceProperty("reWriteBatchedInserts", "true");

        return new HikariDataSource(config);
    }

}
