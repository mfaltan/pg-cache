package io.github.mfaltan.pgcache.core.store;

import io.github.mfaltan.pgcache.core.domain.CacheEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchRead;
import io.github.mfaltan.pgcache.core.domain.PgBatchReadEntry;
import io.github.mfaltan.pgcache.core.exception.PgCacheStoreException;
import io.github.mfaltan.pgcache.core.util.CurrentDateTimeProvider;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class PgCacheStorageImplTest {

    private static final String TABLE = "pgcache";
    private static final String CACHE = "users";

    private static final LocalDateTime NOW = LocalDateTime.of(2025, 1, 1, 12, 0);

    private PgCacheStorageImpl store;

    @Mock
    private DataSource readDataSource, writeDataSource, adminDataSource;
    @Mock
    private CurrentDateTimeProvider timeProvider;
    @Mock
    private Connection connection;
    @Mock
    private PreparedStatement preparedStatement;
    @Mock
    private Statement statement;
    @Mock
    private ResultSet resultSet;
    @Mock
    private CacheEntry cacheEntry;

    @BeforeEach
    void setUp() {
        store = new PgCacheStorageImpl(
                readDataSource,
                writeDataSource,
                adminDataSource,
                timeProvider,
                TABLE
        );
    }

    @AfterEach
    void verifyNoUnexpectedInteractions() {
        verifyNoMoreInteractions(
                readDataSource,
                writeDataSource,
                adminDataSource,
                timeProvider,
                connection,
                preparedStatement,
                statement,
                resultSet,
                cacheEntry
        );
    }

    @Test
    void should_init_store() throws Exception {
        // GIVEN
        var tableSql = """
                CREATE TABLE IF NOT EXISTS "%s" (
                    name TEXT NOT NULL,
                    key BIGINT NOT NULL,
                    raw_key BYTEA NOT NULL,
                    value BYTEA NOT NULL,
                    expires_at TIMESTAMP NOT NULL,
                    PRIMARY KEY (name, key)
                )  PARTITION BY LIST (name)
                """.formatted(TABLE);

        var indexSql = """
                CREATE INDEX IF NOT EXISTS "idx_%s_expires_at"
                ON "%s" (expires_at)
                """.formatted(TABLE, TABLE);

        when(adminDataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);

        //WHEN
        store.init();

        //THEN
        verify(statement).execute(tableSql);
        verify(statement).execute(indexSql);
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void should_quote_partition_identifier_and_escape_cache_name_literal() throws Exception {
        // GIVEN
        var maliciousName = "users\\'); DROP TABLE cache_data;--";
        var partitionSql = """
                CREATE UNLOGGED TABLE IF NOT EXISTS "pgcache_users\\'); DROP TABLE cache_data;--"
                PARTITION OF "pgcache"
                FOR VALUES IN (E'users\\\\''); DROP TABLE cache_data;--')
                """;
        when(adminDataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);

        // WHEN
        store.initCache(maliciousName);

        // THEN
        verify(statement).execute(partitionSql);
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void should_quote_schema_qualified_configured_table_name() throws Exception {
        // GIVEN
        var tableName = "app.cache_data\"; DROP TABLE secret;--";
        store = new PgCacheStorageImpl(readDataSource, writeDataSource, adminDataSource, timeProvider, tableName);
        var tableSql = """
                CREATE TABLE IF NOT EXISTS "app"."cache_data""; DROP TABLE secret;--" (
                    name TEXT NOT NULL,
                    key BIGINT NOT NULL,
                    raw_key BYTEA NOT NULL,
                    value BYTEA NOT NULL,
                    expires_at TIMESTAMP NOT NULL,
                    PRIMARY KEY (name, key)
                )  PARTITION BY LIST (name)
                """;
        var indexSql = """
                CREATE INDEX IF NOT EXISTS "app"."idx_cache_data""; DROP TABLE secret;--_expires_at"
                ON "app"."cache_data""; DROP TABLE secret;--" (expires_at)
                """;
        when(adminDataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);

        // WHEN
        store.init();

        // THEN
        verify(statement).execute(tableSql);
        verify(statement).execute(indexSql);
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void should_init_partition() throws Exception {
        //GIVEN
        var partitionSql = """
                CREATE UNLOGGED TABLE IF NOT EXISTS %s
                PARTITION OF "%s"
                FOR VALUES IN (E'%s')
                """.formatted(getPartitionName(), TABLE, CACHE);

        when(adminDataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);

        //WHEN
        store.initCache(CACHE);

        //THEN
        verify(statement).execute(partitionSql);
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void should_wrap_exception_when_initializing_partition() throws Exception {
        //GIVEN
        var e = new SQLException();
        when(adminDataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute(anyString())).thenThrow(e);

        //WHEN + THEN
        assertThatThrownBy(() -> store.initCache(CACHE))
                .isInstanceOf(PgCacheStoreException.class)
                .hasCause(e);

        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void should_evict_expired() throws Exception {
        //GIVEN
        var sql = """
                DELETE FROM %s
                WHERE ctid IN (
                    SELECT ctid
                    FROM %s
                    WHERE expires_at < ?
                    FOR UPDATE SKIP LOCKED
                    LIMIT ?
                )
                """.formatted(getPartitionName(), getPartitionName());

        when(writeDataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(sql)).thenReturn(preparedStatement);
        when(timeProvider.now()).thenReturn(NOW);
        when(preparedStatement.executeUpdate()).thenReturn(3);

        //WHEN
        var actual = store.evictExpired(10, CACHE);

        //THEN
        assertThat(actual).isEqualTo(3);
        verify(preparedStatement).setTimestamp(1, Timestamp.valueOf(NOW));
        verify(preparedStatement).setInt(2, 10);
        verify(preparedStatement).executeUpdate();
        verify(preparedStatement).close();
        verify(connection).close();
    }

    @Test
    void should_wrap_exception_when_evicting_expired() throws Exception {
        //GIVEN
        var e = new SQLException();
        when(writeDataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(timeProvider.now()).thenReturn(NOW);
        when(preparedStatement.executeUpdate()).thenThrow(e);

        //WHEN + THEN
        assertThatThrownBy(() -> store.evictExpired(11, CACHE))
                .isInstanceOf(PgCacheStoreException.class)
                .hasCause(e);

        verify(preparedStatement).setTimestamp(1, Timestamp.valueOf(NOW));
        verify(preparedStatement).setInt(2, 11);
        verify(preparedStatement).close();
        verify(connection).close();
    }

    @Test
    void should_clear() throws Exception {
        //GIVEN
        var sql = "TRUNCATE TABLE " + getPartitionName();

        when(adminDataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);

        //WHEN
        store.clear(CACHE);

        //THEN
        verify(statement).execute(sql);
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void should_wrap_exception_when_clearing() throws Exception {
        //GIVEN
        var e = new SQLException();
        when(adminDataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute(anyString())).thenThrow(e);

        //WHEN + THEN
        assertThatThrownBy(() -> store.clear(CACHE))
                .isInstanceOf(PgCacheStoreException.class)
                .hasCause(e);

        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void should_read_from_read_data_source_and_complete_future() throws Exception {
        // GIVEN
        var future = new CompletableFuture<CacheEntry>();
        var entry = PgBatchReadEntry.builder()
                                    .name(CACHE)
                                    .key(42L)
                                    .value(future)
                                    .build();
        var batch = PgBatchRead.builder().entries(List.of(entry)).build();

        when(readDataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(timeProvider.now()).thenReturn(NOW);
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, false);
        when(resultSet.getInt("p")).thenReturn(0);
        when(resultSet.getBoolean("found")).thenReturn(true);
        when(resultSet.getBytes("raw_key")).thenReturn(new byte[]{1});
        when(resultSet.getBytes("value")).thenReturn(new byte[]{2});

        // WHEN
        store.processRead(batch);

        // THEN
        assertThat(future.isDone()).isTrue();
        assertThat(future.get().normalizedKey()).containsExactly(1);
        assertThat(future.get().value()).containsExactly(2);
        verify(readDataSource).getConnection();
        verify(connection).prepareStatement(anyString());
        verify(timeProvider).now();
        verify(preparedStatement).setInt(1, 0);
        verify(preparedStatement).setString(2, CACHE);
        verify(preparedStatement).setLong(3, 42L);
        verify(preparedStatement).setTimestamp(4, Timestamp.valueOf(NOW));
        verify(preparedStatement).executeQuery();
        verify(resultSet, times(2)).next();
        verify(resultSet).getInt("p");
        verify(resultSet).getBoolean("found");
        verify(resultSet).getBytes("raw_key");
        verify(resultSet).getBytes("value");
        verify(resultSet).close();
        verify(preparedStatement).close();
        verify(connection).close();
    }

    @Test
    void should_complete_read_future_exceptionally_on_sql_exception() throws Exception {
        // GIVEN
        var future = new CompletableFuture<CacheEntry>();
        var entry = PgBatchReadEntry.builder()
                                    .name(CACHE)
                                    .key(42L)
                                    .value(future)
                                    .build();
        var batch = PgBatchRead.builder().entries(List.of(entry)).build();
        var exception = new SQLException("read failed");

        when(readDataSource.getConnection()).thenThrow(exception);

        // WHEN + THEN
        assertThatThrownBy(() -> store.processRead(batch))
                .isInstanceOf(PgCacheStoreException.class)
                .hasCause(exception);
        assertThat(future.isCompletedExceptionally()).isTrue();
        verify(readDataSource).getConnection();
    }

    private static @NonNull String getPartitionName() {
        return "\"" + TABLE + "_" + CACHE + "\"";
    }
}