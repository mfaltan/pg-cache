package io.github.mfaltan.pgcache.core;

import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class SimplePgOperationsIT {

    static final Executor SYNC_EXECUTOR = Runnable::run;

    @Container
    @SuppressWarnings("resource")
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16")
                    .withDatabaseName("pgcache")
                    .withUsername("test")
                    .withPassword("test");
    private DataSource dataSource;

    @BeforeEach
    void setup() {
        var ds = new org.postgresql.ds.PGSimpleDataSource();
        ds.setURL(postgres.getJdbcUrl());
        ds.setUser(postgres.getUsername());
        ds.setPassword(postgres.getPassword());
        this.dataSource = ds;
    }
/* need complete rework
    @Test
    void should_create_table_and_index() throws Exception {
        var executorHolder = Mockito.mock(PgCacheExecutorHolder.class);
        when(executorHolder.getGetExecutor()).thenReturn(SYNC_EXECUTOR);
        when(executorHolder.getWriteExecutor()).thenReturn(SYNC_EXECUTOR);
        when(executorHolder.getClearExecutor()).thenReturn(SYNC_EXECUTOR);

        var store = new PgCacheStoreImpl(dataSource, dataSource, dataSource, LocalDateTime::now, "cache_data");
        store.init();
        var batchService = new PgBatchServiceImpl(store, executorHolder, 10);
        try (var conn = dataSource.getConnection();
             var stmt = conn.createStatement()) {

            var rs = stmt.executeQuery("""
                        SELECT tablename
                        FROM pg_tables
                        WHERE tablename = 'cache_data'
                    """);

            assertThat(rs.next()).isTrue();
        }

        var cache = getCache(store);
        var someKey = "someKey";

        var someValue = List.of(UUID.randomUUID(), UUID.randomUUID());
        assert cache != null;
        cache.put(someKey, someValue);
        var storedValue = cache.get(someKey);
        assert storedValue != null;
        assertThat(storedValue.get()).isEqualTo(someValue);

        cache.evict(someKey);
        storedValue = cache.get(someKey);
        assertThat(storedValue).isNull();

        cache.put(someKey, someValue);
        cache.clear();
        storedValue = cache.get(someKey);
        assertThat(storedValue).isNull();

        cache.put(someKey, null);
        storedValue = cache.get(someKey);
        assert storedValue != null;
        assertThat(storedValue.get()).isNull();
    }

    private static Cache getCache(PgCacheStoreImpl store) {
        var pgCacheProperties = new PgCacheProperties();
        pgCacheProperties.setCleanupEnabled(false);
        pgCacheProperties.setDefaultTtlSeconds(10);
        pgCacheProperties.getCaches().put("cache1", new PgCacheProperties.CacheProperties());
        var cacheResilienceFactory = new NoOpCacheResilienceFactory();
        var pgCacheMetricsFactory = new NoOpPgCacheMetricsFactory();

        //var executorHolder = new PgCacheExecutorHolder(pgCacheProperties.getAsync(), (s) -> (s));
        //executorHolder.initialize();
        ObjectMapper mapper = new ObjectMapper();
        JavaType valueType = mapper.getTypeFactory().constructCollectionType(List.class, UUID.class);
        PgCacheValueSerializer<List<UUID>> valueSerializer = new PgCacheValueSerializer<>() {
            @Override
            public byte[] serializeValue(List<UUID> value) {
                try {
                    return mapper.writeValueAsBytes(value);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }

            @Override
            public List<UUID> deserialize(byte[] bytes) {
                try {
                    return mapper.readValue(bytes, valueType);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
        };
        var serializerConfiguration = PgCacheSerializerConfiguration.builder()
                                                                     .serializerConfiguration("cache1", valueSerializer)
                                                                     .build();
        var cacheFactory = new PgCacheFactoryImpl(store, executorHolder,
                                                  new PgCacheKeySerializerDefault(mapper),
                                                  serializerConfiguration, pgCacheProperties);
        var cacheManager = new PgCacheManager(cacheFactory, cacheResilienceFactory, pgCacheMetricsFactory, pgCacheProperties);
        cacheManager.init();

        return cacheManager.getCache("cache1");
    }
*/
}