package io.github.mfaltan.pgcache.core.cache;

import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.batch.PgBatchService;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerConfiguration;
import io.github.mfaltan.pgcache.core.serializer.PgCacheValueSerializer;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.resilience.CacheResilience;

public class PgCacheFactoryImpl extends AbstractPgCacheFactory implements PgCacheFactory {

    public PgCacheFactoryImpl(PgBatchService batchService,
                              PgCacheStorage store,
                              PgCacheExecutorHolder executorHolder,
                              PgCacheKeySerializer defaultKeySerializer,
                              PgCacheSerializerConfiguration serializerConfiguration,
                              PgCacheProperties properties) {
        super(batchService, store, executorHolder, defaultKeySerializer, serializerConfiguration, properties);
    }

    /** {@inheritDoc} */
    @Override
    protected PgCache createCache(String name,
                                  PgBatchService batchService,
                                  PgCacheStorage store,
                                  PgCacheExecutorHolder executorHolder,
                                  CacheResilience resilience,
                                  PgCacheMetrics metrics,
                                  PgCacheKeySerializer keySerializer,
                                  PgCacheValueSerializer<?> valueSerializer,
                                  PgCacheProperties properties) {
        return new PgCacheImpl(name, batchService, store, executorHolder, resilience, metrics, keySerializer, valueSerializer, properties);
    }
}
