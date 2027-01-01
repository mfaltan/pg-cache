package io.github.mfaltan.pgcache.core.store;


import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.core.domain.CacheEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchEvict;
import io.github.mfaltan.pgcache.core.domain.PgBatchEvictEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchMetricsHolder;
import io.github.mfaltan.pgcache.core.domain.PgBatchRead;
import io.github.mfaltan.pgcache.core.domain.PgBatchStore;
import io.github.mfaltan.pgcache.core.domain.PgBatchStoreEntry;
import io.github.mfaltan.pgcache.core.exception.PgCacheStoreException;
import io.github.mfaltan.pgcache.core.util.CurrentDateTimeProvider;
import jakarta.annotation.PostConstruct;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

import static io.github.mfaltan.pgcache.common.Constants.MARKER;

/**
 * PostgreSQL implementation of cache storage and batch operations.
 */
@Slf4j
@EqualsAndHashCode
public class PgCacheStorageImpl implements PgCacheStorage {

    private final DataSource readDataSource;
    private final DataSource writeDataSource;
    private final DataSource adminDataSource;
    private final CurrentDateTimeProvider timeProvider;
    private final String tableName;
    private final String quotedTableName;

    /**
     * Creates a store backed by separate read, write, and administrative data sources.
     *
     * @param readDataSource  data source for cache reads
     * @param writeDataSource data source for cache writes
     * @param adminDataSource data source for schema and cache-wide operations
     * @param timeProvider    source of the current time
     * @param tableName       parent table name, optionally schema-qualified with dot-separated components
     */
    public PgCacheStorageImpl(DataSource readDataSource, DataSource writeDataSource, DataSource adminDataSource, CurrentDateTimeProvider timeProvider, String tableName) {
        this.readDataSource = readDataSource;
        this.writeDataSource = writeDataSource;
        this.adminDataSource = adminDataSource;
        this.timeProvider = timeProvider;
        this.tableName = requireName(tableName, "tableName");
        this.quotedTableName = quoteQualifiedIdentifier(this.tableName);
    }

    /**
     * Initializes the parent cache table and its expiration index.
     *
     * @throws SQLException if the database cannot initialize the cache schema
     */
    @PostConstruct
    public void init() throws SQLException {
        initMainTable();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void initCache(String name) {
        var partitionName = getPartitionName(name);
        initializePartition(name, partitionName);
    }

    @Override
    public void processRead(PgBatchRead pgBatch) {
        var entries = pgBatch.entries();
        if (entries.isEmpty()) {
            return;
        }
        var values = String.join(", ", Collections.nCopies(entries.size(), "(?, ?, ? )"));
        var sql = """
                WITH input (p, name, key) AS (
                    VALUES %s
                )
                SELECT input.p,
                       cache.key IS NOT NULL AS found,
                       cache.raw_key,
                       cache.value
                FROM input
                LEFT JOIN %s cache
                    ON cache.name = input.name
                   AND cache.key = input.key
                   AND cache.expires_at > ?
                ORDER BY input.p
                """.formatted(values, quotedTableName);

        try (Connection conn = readDataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int parameter = 1;
            for (int i = 0; i < entries.size(); i++) {
                var request = entries.get(i);
                ps.setInt(parameter++, i);
                ps.setString(parameter++, request.name());
                ps.setLong(parameter++, request.key());
            }
            ps.setTimestamp(parameter, Timestamp.valueOf(timeProvider.now()));

            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    int p = rs.getInt("p");
                    if (p < 0 || p >= entries.size()) {
                        throw new SQLException("Unexpected p returned by GET batch query: " + p);
                    }
                    var entry = entries.get(p);
                    var future = entry.value();
                    boolean found = rs.getBoolean("found");
                    if (found) {
                        log.debug(Constants.MARKER, "found value for key [{}]", p);
                        future.complete(CacheEntry.builder()
                                                  .normalizedKey(rs.getBytes("raw_key"))
                                                  .value(rs.getBytes("value"))
                                                  .build());
                    } else {
                        log.debug(Constants.MARKER, "Key [{}] not found in cache [{}]", entry.key(), entry.name());
                        future.complete(null);
                    }
                }
            }
        } catch (SQLException e) {
            throw new PgCacheStoreException("Failed to READ cache entries", e);
        } catch (RuntimeException e) {
            throw new PgCacheStoreException("Unexpected failure while reading cache entries", e);
        } finally {
            for (var entry : entries) {
                var future = entry.value();
                if (!future.isDone()) {
                    future.completeExceptionally(
                            new PgCacheStoreException("READ cache batch did not produce a result"));
                }
            }
        }
    }

    @Override
    public void processStore(PgBatchStore pgBatch) {

        var entriesByKey = new LinkedHashMap<SeenKey, PgBatchStoreEntry>();
        var skippedEntries = new ArrayList<PgBatchStoreEntry>();
        for (var entry : pgBatch.entries()) {
            var skipped = entriesByKey.put(new SeenKey(entry.name(), entry.key()), entry);
            if (skipped != null) {
                skippedEntries.add(skipped);
            }
        }
        var entries = entriesByKey.values();

        var sql = """
                INSERT INTO %s (name, key, raw_key, value, expires_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (name, key)
                DO UPDATE SET
                    raw_key = EXCLUDED.raw_key,
                    value = EXCLUDED.value,
                    expires_at = EXCLUDED.expires_at
                """.formatted(quotedTableName);

        try (Connection conn = writeDataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (var entry : entries) {
                ps.setString(1, entry.name());
                ps.setLong(2, entry.key());
                ps.setBytes(3, entry.entry().normalizedKey());
                ps.setBytes(4, entry.entry().value());
                ps.setTimestamp(5, Timestamp.valueOf(timeProvider.now().plusSeconds(entry.ttlSeconds())));
                ps.addBatch();
            }

            var res = ps.executeBatch();
            doStoreMetrics(entries, res, skippedEntries);
        } catch (SQLException e) {
            for (PgBatchStoreEntry entry : pgBatch.entries()) {
                safeFailMetrics(entry, 1);
            }
            throw new PgCacheStoreException("Failed to STORE cache entries", e);
        }
    }


    @Override
    public void processEvict(PgBatchEvict pgBatch) {
        Set<SeenKey> seen = new HashSet<>();

        var entries = pgBatch.entries().stream()
                             .filter(entry -> seen.add(new SeenKey(entry.name(), entry.key())))
                             .toList();

        var sql = """
                DELETE FROM %s
                WHERE name = ? AND key = ?
                """.formatted(quotedTableName);

        try (Connection conn = writeDataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (var entry : entries) {
                ps.setString(1, entry.name());
                ps.setLong(2, entry.key());
                ps.addBatch();
            }
            var res = ps.executeBatch();
            for (int i = 0; i < entries.size(); i++) {
                if (i >= res.length) {
                    safeFailMetrics(entries.get(i), 1);
                } else if (res[i] > 0) {
                    safeSuccessMetrics(entries.get(i), res[i]);
                } else if (res[i] == Statement.SUCCESS_NO_INFO) {
                    safeSuccessMetrics(entries.get(i), 1);
                } else if (res[i] == Statement.EXECUTE_FAILED) {
                    safeFailMetrics(entries.get(i), 1);
                }
            }

        } catch (SQLException e) {
            for (PgBatchEvictEntry entry : pgBatch.entries()) {
                safeFailMetrics(entry, 1);
            }
            throw new PgCacheStoreException("Failed to EVICT cache entries", e);
        }
    }

    record SeenKey(String cache, Long key) {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int evictExpired(int limit, String name) {
        log.debug(Constants.MARKER, "Evicting expired entries from cache [{}]", name);

        var partitionName = getPartitionName(name);
        var sql = """
                DELETE FROM %s
                WHERE ctid IN (
                    SELECT ctid
                    FROM %s
                    WHERE expires_at < ?
                    FOR UPDATE SKIP LOCKED
                    LIMIT ?
                )
                """.formatted(partitionName, partitionName);
        var now = timeProvider.now();

        try {
            try (var conn = writeDataSource.getConnection();
                 var ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(now));
                ps.setInt(2, limit);
                int removedCount = ps.executeUpdate();

                log.info(MARKER, "Part of the expired entries for cache [{}] was evicted", name);
                return removedCount;
            }
        } catch (SQLException e) {
            throw new PgCacheStoreException("Limited evict failed", e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clear(String name) {
        var partitionName = getPartitionName(name);

        log.info(MARKER, "Truncating whole partition [{}]", partitionName);

        var sql = "TRUNCATE TABLE " + partitionName;

        try (Connection conn = adminDataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(sql);

        } catch (SQLException e) {
            throw new PgCacheStoreException("Failed to CLEAR cache", e);
        }
    }

    private void initMainTable() throws SQLException {
        log.info(MARKER, "Initializing pg cache table");

        String tableSql = """
                CREATE TABLE IF NOT EXISTS %s (
                    name TEXT NOT NULL,
                    key BIGINT NOT NULL,
                    raw_key BYTEA NOT NULL,
                    value BYTEA NOT NULL,
                    expires_at TIMESTAMP NOT NULL,
                    PRIMARY KEY (name, key)
                )  PARTITION BY LIST (name)
                """.formatted(quotedTableName);

        String indexSql = """
                CREATE INDEX IF NOT EXISTS %s
                ON %s (expires_at)
                """.formatted(getIndexName(), quotedTableName);

        try (Connection conn = adminDataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            // 1. create table
            stmt.execute(tableSql);

            // 2. create index
            stmt.execute(indexSql);
        }
    }

    private void initializePartition(String name, String partitionName) {
        log.info(MARKER, "Initializing pg cache partition [{}]", partitionName);

        var partitionSql = """
                CREATE UNLOGGED TABLE IF NOT EXISTS %s
                PARTITION OF %s
                FOR VALUES IN (%s)
                """.formatted(partitionName, quotedTableName, quoteLiteral(name));

        try (Connection conn = adminDataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(partitionSql);
        } catch (SQLException e) {
            throw new PgCacheStoreException("Error when creating partition", e);
        }
    }

    private String getPartitionName(String name) {
        var nameParts = tableName.split("\\.", -1);
        nameParts[nameParts.length - 1] = nameParts[nameParts.length - 1] + "_" + requireName(name, "cache name");
        return quoteIdentifierParts(nameParts);
    }

    private String getIndexName() {
        var nameParts = tableName.split("\\.", -1);
        var leaf = nameParts.length - 1;
        nameParts[leaf] = "idx_" + nameParts[leaf] + "_expires_at";
        return quoteIdentifierParts(nameParts);
    }

    private static String quoteQualifiedIdentifier(String identifier) {
        return quoteIdentifierParts(identifier.split("\\.", -1));
    }

    private static String quoteIdentifierParts(String[] parts) {
        var quotedParts = new ArrayList<String>(parts.length);
        for (var part : parts) {
            quotedParts.add("\"" + requireName(part, "SQL identifier").replace("\"", "\"\"") + "\"");
        }
        return String.join(".", quotedParts);
    }

    private static String quoteLiteral(String value) {
        return "E'" + requireName(value, "cache name")
                .replace("\\", "\\\\")
                .replace("'", "''") + "'";
    }

    private static String requireName(String value, String description) {
        if (value == null || value.isEmpty() || value.indexOf('\0') >= 0) {
            throw new IllegalArgumentException(description + " must be non-empty and must not contain NUL");
        }
        return value;
    }

    private static void doStoreMetrics(Collection<PgBatchStoreEntry> entries, int[] res, ArrayList<PgBatchStoreEntry> skippedEntries) {
        try {
            int i = 0;
            for (PgBatchStoreEntry entry : entries) {
                if (i >= res.length) {
                    safeFailMetrics(entry, 1);
                } else if (res[i] > 0) {
                    safeSuccessMetrics(entry, res[i]);
                } else if (res[i] == Statement.SUCCESS_NO_INFO) {
                    safeSuccessMetrics(entry, 1);
                } else {
                    safeFailMetrics(entry, 1);
                }
                i++;
            }
            skippedEntries.forEach(entry -> safeCollisionMetrics(entry, 1));
        } catch (RuntimeException e) {
            log.warn("Unexpected error while executing store metrics", e);
        }
    }

    private static void safeSuccessMetrics(PgBatchMetricsHolder metricsHolder, int count) {
        try {
            var metrics = metricsHolder.metrics();
            metrics.success().accept(count);
        } catch (RuntimeException e) {
            log.warn("Error while executing success metrics", e);
        }
    }

    private static void safeFailMetrics(PgBatchMetricsHolder metricsHolder, int count) {
        try {
            var metrics = metricsHolder.metrics();
            metrics.fail().accept(count);
        } catch (RuntimeException e) {
            log.warn("Error while executing fail metrics", e);
        }
    }

    private static void safeCollisionMetrics(PgBatchMetricsHolder metricsHolder, int count) {
        try {
            var metrics = metricsHolder.metrics();
            metrics.collision().accept(count);
        } catch (RuntimeException e) {
            log.warn("Error while executing collision metrics", e);
        }
    }
}
