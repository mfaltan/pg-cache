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
     * Default timeout for synchronous cache reads, in milliseconds.
     */
    private int defaultGetTimeoutMs = 1000;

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

    /**
     * Per-cache TTL, synchronous read timeout, and disabled-state configuration.
     */
    @Getter
    @Setter
    public static class CacheProperties implements StoreProperties {

        /**
         * Disables caching for this cache.
         */
        private boolean disabled;
        /**
         * TTL in seconds (optional, falls back to default)
         */
        private Integer ttlSeconds;
        /**
         * Maximum time a synchronous cache read waits for the batched database result, in milliseconds.
         * Optional; falls back to the global default when unset.
         */
        private Integer getTimeoutMs;
    }

    /**
     * JDBC pool settings for a read, write, or administrative data source.
     */
    @Getter
    @Setter
    public static class DataSourceProperties {
        /**
         * JDBC connection URL.
         */
        private String url;
        /**
         * JDBC username.
         */
        private String username;
        /**
         * JDBC password.
         */
        private String password;
        /**
         * Fully qualified JDBC driver class name.
         */
        private String driverClassName = "org.postgresql.Driver";
        /**
         * Maximum pool size.
         */
        private int maximumPoolSize = 10;
        /**
         * Minimum number of idle connections.
         */
        private int minimumIdle;
        /**
         * Maximum wait for a connection, in milliseconds.
         */
        private long connectionTimeoutMs = 30000;
        /**
         * Maximum idle time, in milliseconds.
         */
        private long idleTimeoutMs = 600000;
        /**
         * Maximum connection lifetime, in milliseconds.
         */
        private long maxLifetimeMs = 1800000;
        /**
         * Driver-specific properties passed to the JDBC datasource.
         */
        private final Map<String, String> dataSourceProperties = new HashMap<>();
    }

    /**
     * Thread, queue, and batch-drain settings for cache operations.
     */
    @Getter
    @Setter
    public static class AsyncProperties {
        /**
         * Number of read batch worker threads.
         */
        private int readThreads = 2;
        /**
         * Number of store batch worker threads.
         */
        private int storeThreads = 2;
        /**
         * Number of clear-operation threads.
         */
        private int clearThreads = 1;
        /**
         * Number of eviction batch worker threads.
         */
        private int evictThreads = 1;
        /**
         * Number of expired-entry eviction threads.
         */
        private int evictExpiredThreads = 1;

        /**
         * Maximum number of read entries drained per batch.
         */
        private int readDrainSize = 20;
        /**
         * Maximum number of store entries drained per batch.
         */
        private int storeDrainSize = 20;
        /**
         * Maximum number of eviction entries drained per batch.
         */
        private int evictDrainSize = 20;

        /**
         * Queue capacity for clear operations.
         */
        private int clearQueueSize = Integer.MAX_VALUE;
        /**
         * Queue capacity for expired-entry eviction operations.
         */
        private int evictExpiredQueueSize = Integer.MAX_VALUE;
    }
}