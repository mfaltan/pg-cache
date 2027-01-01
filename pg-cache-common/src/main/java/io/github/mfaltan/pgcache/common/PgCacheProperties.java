package io.github.mfaltan.pgcache.common;

import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class PgCacheProperties {

    /**
     * Enables pg-cache integration
     */
    private boolean enabled = false;

    /**
     * Table name for cache
     */
    private String tableName = "cache_data";

    /**
     * Default TTL
     */
    private int defaultTtlSeconds = 30 * 60;

    /**
     * Async get timeout in seconds
     */
    private int asyncGetTimeout = 5;

    /**
     * Async get with loader timeout in seconds
     */
    private int asyncGetWithLoaderTimeout = 30;

    /**
     * Default cleanup setup
     */
    private boolean cleanupEnabled = false;
    private int cleanupLimit = 1000;

    /**
     * Per-cache configuration
     */
    private final Map<String, CacheProperties> caches = new HashMap<>();

    private final AsyncProperties async = new AsyncProperties();

    /**
     * Scheduled jobs will create unique UUID and put it to MDC context under this key
     */
    private String traceIdKey = "traceId";

    private final DataSourceProperties dataSource = new DataSourceProperties();
    private final DataSourceProperties writeDataSource = new DataSourceProperties();
    private final DataSourceProperties adminDatasource = new DataSourceProperties();

    @Getter
    @Setter
    public static class CacheProperties implements StoreProperties {

        private boolean disabled;
        /**
         * TTL in seconds (optional, falls back to default)
         */
        private Integer ttlSeconds;
    }

    @Getter
    @Setter
    public static class DataSourceProperties {
        private String url;
        private String username;
        private String password;
        private String driverClassName = "org.postgresql.Driver";
        private int maximumPoolSize = 10;
        private int minimumIdle;
        private long connectionTimeoutMs = 30000;
        private long idleTimeoutMs = 600000;
        private long maxLifetimeMs = 1800000;
    }

    @Getter
    @Setter
    public static class AsyncProperties {
        private int readThreads = 2;
        private int storeThreads = 2;
        private int clearThreads = 1;
        private int evictThreads = 1;
        private int evictExpiredThreads = 1;

        private int readDrainSize = 20;
        private int storeDrainSize = 20;
        private int evictDrainSize = 20;

        private int clearQueueSize = Integer.MAX_VALUE;
        private int evictExpiredQueueSize = Integer.MAX_VALUE;
    }
}