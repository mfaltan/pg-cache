package io.github.mfaltan.pgcache.core.cache;

import com.google.common.hash.Hashing;
import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.batch.PgBatchService;
import io.github.mfaltan.pgcache.core.domain.CacheEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchEvictEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchMetrics;
import io.github.mfaltan.pgcache.core.domain.PgBatchReadEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchStoreEntry;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheValueSerializer;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.resilience.CacheResilience;
import jakarta.annotation.Nonnull;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskRejectedException;

import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static java.util.Objects.requireNonNull;

/**
 * PostgreSQL-backed cache.
 * <p>
 * If an asynchronous operation is rejected with a {@link TaskRejectedException}, a warning is logged and the operation
 * is skipped without propagating the exception.
 */
@Slf4j
@EqualsAndHashCode
public class PgCacheImpl implements PgCache {
    private final String name;
    private final PgBatchService batchService;
    private final PgCacheStorage store;
    private final PgCacheExecutorHolder executorHolder;
    private final CacheResilience resilience;
    private final PgCacheMetrics metrics;
    private final PgCacheKeySerializer keySerializer;
    private final PgCacheValueSerializer<?> valueSerializer;
    private final PgCacheNoOp cacheNoOp;
    private final int ttlSeconds;
    private final int getTimeoutMs;
    private final int asyncGetTimeout;
    private final int asyncGetWithLoaderTimeout;

    public PgCacheImpl(String name,
                       PgBatchService batchService,
                       PgCacheStorage store,
                       PgCacheExecutorHolder executorHolder,
                       CacheResilience resilience,
                       PgCacheMetrics metrics,
                       PgCacheKeySerializer keySerializer,
                       PgCacheValueSerializer<?> valueSerializer,
                       PgCacheProperties properties) {
        this.name = name;
        this.batchService = batchService;
        this.store = store;
        this.executorHolder = executorHolder;
        this.resilience = resilience;
        this.metrics = metrics;
        this.keySerializer = requireNonNull(keySerializer, "keySerializer must not be null");
        this.valueSerializer = requireNonNull(valueSerializer, "valueSerializer must be configured for each cache");
        this.cacheNoOp = new PgCacheNoOp(name, PgCacheNoOp.Type.TEMPORARILY);

        var prop = properties.getCaches().get(name);
        this.ttlSeconds = getOrDefault(prop, () -> prop.getTtlSeconds(), properties.getDefaultTtlSeconds());
        this.getTimeoutMs = getOrDefault(prop, () -> prop.getGetTimeoutMs(), properties.getDefaultGetTimeoutMs());
        this.asyncGetTimeout = properties.getAsyncGetTimeout();
        this.asyncGetWithLoaderTimeout = properties.getAsyncGetWithLoaderTimeout();
    }

    private static <T> T getOrDefault(PgCacheProperties.CacheProperties prop, Supplier<T> supplier, T defaultValue) {
        if (prop == null) {
            return defaultValue;
        }
        var value = supplier.get();
        return value != null ? value : defaultValue;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Nonnull
    public String getName() {
        return name;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Nonnull
    public Object getNativeCache() {
        return store;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ValueWrapper get(@Nonnull Object key) {
        return resilience.execute(() -> trackFailure(() -> getInternal(key)), () -> getCacheNoOp().get(key));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public <T> T get(@Nonnull Object key, Class<T> type) {
        return resilience.execute(() -> trackFailure(() -> getInternal(key, type)), () -> getCacheNoOp().get(key, type));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(@Nonnull Object key, @Nonnull Callable<T> valueLoader) {
        ValueWrapper wrapper = get(key);

        if (wrapper != null) {
            return (T) wrapper.get();
        }
        T value;
        try {
            log.debug(Constants.MARKER, "About to call loader for key [{}] and cache [{}]", key, name);
            value = valueLoader.call();
        } catch (Exception e) {
            safelyRecordMetric(() -> metrics.fail(1));
            throw new ValueRetrievalException(key, valueLoader, e);
        }
        put(key, value);
        return value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void put(@Nonnull Object key, Object value) {
        log.debug(Constants.MARKER, "About to put value with key [{}] to cache [{}]", key, name);
        resilience.execute(() -> trackFailure(() -> putInternal(key, value)), () -> getCacheNoOp().put(key, value));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evict(@Nonnull Object key) {
        log.debug(Constants.MARKER, "About to evict value with key [{}] from cache [{}]", key, name);
        resilience.execute(() -> trackFailure(() -> evictInternal(key)), () -> getCacheNoOp().evict(key));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clear() {
        var executor = executorHolder.getClearExecutor();
        log.debug(Constants.MARKER, "About to clear cache [{}]", name);
        executeAsync(executor, "clear", () -> resilience.execute(() -> trackFailure(() -> {
            store.clear(name);
            safelyRecordMetric(() -> metrics.clear(1));
        }), getCacheNoOp()::clear));
    }

    /**
     * Retrieves a cached value asynchronously.
     *
     * @param key cache key
     * @return a future completed with the cached value, or {@code null} when absent
     */
    @Override
    public CompletableFuture<?> retrieve(Object key) {
        return CompletableFuture.supplyAsync(() -> get(key)).orTimeout(asyncGetTimeout, TimeUnit.SECONDS);
    }

    /**
     * Retrieves a cached value asynchronously, loading and caching it when absent.
     *
     * @param key         cache key
     * @param valueLoader asynchronous value loader
     * @param <T>         value type
     * @return a future completed with the cached or loaded value
     */
    @Override
    public <T> CompletableFuture<T> retrieve(Object key, Supplier<CompletableFuture<T>> valueLoader) {
        Callable<T> valueCallable = () -> valueLoader.get().get();
        return CompletableFuture.supplyAsync(() -> get(key, valueCallable)).orTimeout(asyncGetWithLoaderTimeout, TimeUnit.SECONDS);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void evictExpired(int limit) {
        var executor = executorHolder.getEvictExpiredExecutor();
        log.debug(Constants.MARKER, "About to evict expired from cache [{}]", name);
        executeAsync(executor, "evict-expired", () -> resilience.execute(() -> trackFailure(() -> {
            int removedCount = store.evictExpired(limit, name);
            safelyRecordMetric(() -> metrics.evictExpired(removedCount));
        }), () -> getCacheNoOp().evictExpired(limit)));
    }

    private void executeAsync(Executor executor, String operation, Runnable task) {
        try {
            executor.execute(task);
        } catch (TaskRejectedException e) {
            safelyRecordMetric(() -> metrics.fail(1));
            log.warn(Constants.MARKER, "Asynchronous cache operation [{}] for cache [{}] rejected; operation was skipped", operation, name, e);
        }
    }

    /**
     * Reads a cache entry using this cache's configured value serializer.
     */
    protected ValueWrapper getInternal(Object key) {
        CacheEntry data = getCacheEntry(key);
        if (data == null) {
            return null;
        } else if (data.value() == null) {
            return () -> null;
        } else {
            Object value = deserializeValue(data.value());
            return () -> value;
        }
    }

    /**
     * Reads and deserializes a cache entry to the requested class.
     *
     * @param key  cache key
     * @param type requested value class
     * @param <T>  value type
     * @return the cached value, or {@code null} if absent
     */
    protected <T> T getInternal(Object key, Class<T> type) {
        CacheEntry data = getCacheEntry(key);
        if (data == null || data.value() == null) {
            return null;
        } else {
            return type.cast(deserializeValue(data.value()));
        }
    }

    /**
     * Serializes and stores a value under the normalized key.
     *
     * @param key   cache key
     * @param value value to store
     */
    protected void putInternal(Object key, Object value) {
        byte[] normalizedKey = normalizeKey(key);
        Long longKey = generateKey(normalizedKey);

        byte[] serializedValue = serializeValue(value);

        var entry = CacheEntry.builder()
                              .normalizedKey(normalizedKey)
                              .value(serializedValue)
                              .build();

        PgBatchMetrics batchMetrics = PgBatchMetrics.builder()
                                                    .success(metrics::upsert)
                                                    .fail(metrics::fail)
                                                    .collision(metrics::collision)
                                                    .build();

        PgBatchStoreEntry batchEntry = PgBatchStoreEntry.builder()
                                                        .name(name)
                                                        .key(longKey)
                                                        .entry(entry)
                                                        .ttlSeconds(ttlSeconds)
                                                        .metrics(batchMetrics)
                                                        .build();

        batchService.add(batchEntry);
    }

    /**
     * Removes the entry identified by the normalized key.
     *
     * @param key cache key
     */
    protected void evictInternal(Object key) {
        byte[] normalizedKey = normalizeKey(key);
        Long longKey = generateKey(normalizedKey);

        PgBatchMetrics batchMetrics = PgBatchMetrics.builder()
                                                    .success(metrics::evict)
                                                    .fail(metrics::fail)
                                                    .build();

        PgBatchEvictEntry batchEntry = PgBatchEvictEntry.builder()
                                                        .name(name)
                                                        .key(longKey)
                                                        .metrics(batchMetrics)
                                                        .build();

        batchService.add(batchEntry);
    }

    /**
     * Returns the no-op cache used when a cache operation must be bypassed.
     *
     * @return no-op cache instance
     */
    protected PgCacheNoOp getCacheNoOp() {
        return cacheNoOp;
    }

    /**
     * Hashes the normalized key for use as the store's database key.
     *
     * @param normalizedKey serialized key
     * @return 64-bit cache key
     */
    protected Long generateKey(byte[] normalizedKey) {
        return Hashing.murmur3_128()
                      .hashBytes(normalizedKey)
                      .asLong();
    }

    /**
     * Serializes the raw key to its normalized byte representation.
     *
     * @param key cache key
     * @return normalized key bytes
     */
    protected byte[] normalizeKey(Object key) {
        return serializeKey(key);
    }

    /**
     * Loads an entry and verifies that its full normalized key matches.
     *
     * @param key internal key
     * @return matching entry, or {@code null} if absent or a hash collision occurred
     */
    protected CacheEntry getCacheEntry(Object key) {
        byte[] normalizedKey = normalizeKey(key);
        Long longKey = generateKey(normalizedKey);

        CompletableFuture<CacheEntry> future = new CompletableFuture<>();
        PgBatchReadEntry batchEntry = PgBatchReadEntry.builder()
                                                      .name(name)
                                                      .key(longKey)
                                                      .value(future).build();
        batchService.add(batchEntry);

        CacheEntry data;
        try {
            data = batchEntry.value().get(getTimeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (ExecutionException | TimeoutException e) {
            safelyRecordMetric(() -> metrics.fail(1));
            return null;
        }

        if (data == null) {
            safelyRecordMetric(() -> metrics.miss(1));
            return null;
        } else if (!Arrays.equals(data.normalizedKey(), normalizedKey)) {
            log.warn(Constants.MARKER, "Hash collision detected for cache [{}] and key [{}]", name, key);
            safelyRecordMetric(() -> metrics.collision(1));
            return null;
        }
        safelyRecordMetric(() -> metrics.hit(1));
        return data;
    }

    /**
     * Deserializes a cached value using the configured serializer.
     *
     * @param value serialized value
     * @return deserialized value
     */
    protected Object deserializeValue(byte[] value) {
        return valueSerializer.deserialize(value);
    }

    /**
     * Serializes a value using the configured serializer.
     *
     * @param value value to serialize
     * @return serialized value
     */
    protected byte[] serializeValue(Object value) {
        return serializeTypedValue(value, valueSerializer);
    }

    @SuppressWarnings("unchecked")
    private static <T> byte[] serializeTypedValue(Object value, PgCacheValueSerializer<T> serializer) {
        return serializer.serializeValue((T) value);
    }

    /**
     * Serializes a key using the configured key serializer.
     *
     * @param value raw key
     * @return serialized key
     */
    protected byte[] serializeKey(Object value) {
        return keySerializer.serializeKey(value);
    }

    private <T> T trackFailure(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (RuntimeException e) {
            safelyRecordMetric(() -> metrics.fail(1));
            throw e;
        }
    }

    private void trackFailure(Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException e) {
            safelyRecordMetric(() -> metrics.fail(1));
            throw e;
        }
    }

    private void safelyRecordMetric(Runnable metricCall) {
        try {
            metricCall.run();
        } catch (RuntimeException e) {
            log.warn(Constants.MARKER, "Failed to record metrics for cache [{}]", name, e);
        }
    }
}
