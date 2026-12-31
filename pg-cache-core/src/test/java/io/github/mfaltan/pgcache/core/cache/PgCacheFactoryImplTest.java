package io.github.mfaltan.pgcache.core.cache;

import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheValueSerializer;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.resilience.CacheResilience;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PgCacheFactoryImplTest extends AbstractPgCacheFactoryTest{

    @BeforeEach
    void init() {
        this.factory = new PgCacheFactoryImpl(batchService, store, executorHolder, defaultKeySerializer, serializerConfiguration, properties);
    }

    @Override
    PgCacheImpl createExpectedCache(String name, PgCacheStorage store, PgCacheExecutorHolder cacheExecutorHolder, CacheResilience cacheResilience, PgCacheMetrics metrics, PgCacheKeySerializer keySerializer, PgCacheValueSerializer<?> valueSerializer, PgCacheProperties properties) {
        return new PgCacheImpl(name, batchService, store, executorHolder, cacheResilience, metrics, keySerializer, valueSerializer, properties);
    }
}