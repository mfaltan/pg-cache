package io.github.mfaltan.pgcache.core.cache;

import com.google.common.hash.Hashing;
import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.domain.CacheEntry;
import io.github.mfaltan.pgcache.core.domain.KeyEntry;
import io.github.mfaltan.pgcache.core.exception.PgCacheKeyException;
import io.github.mfaltan.pgcache.core.executor.CacheExecutorHolder;
import io.github.mfaltan.pgcache.core.serializer.PgCacheGeneralSerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializer;
import io.github.mfaltan.pgcache.core.serializer.PgCacheSerializerPair;
import io.github.mfaltan.pgcache.core.store.PgCacheStore;
import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.resilience.CacheResilience;
import jakarta.annotation.Nonnull;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskRejectedException;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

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
    private final PgCacheStore store;
    private final CacheExecutorHolder executorHolder;
    private final CacheResilience resilience;
    private final PgCacheMetrics metrics;
    private final PgCacheGeneralSerializer generalSerializer;
    private final PgCacheSerializerPair serializerPair;
    private final PgCacheNoOp cacheNoOp;
    private final int ttlSeconds;
    private final int asyncGetTimeout;
    private final int asyncGetWithLoaderTimeout;

    public PgCacheImpl(String name,
                       PgCacheStore store,
                       CacheExecutorHolder executorHolder,
                       CacheResilience resilience,
                       PgCacheMetrics metrics,
                       PgCacheGeneralSerializer generalSerializer,
                       PgCacheSerializerPair serializerPair,
                       PgCacheProperties properties) {
        this.name = name;
        this.store = store;
        this.executorHolder = executorHolder;
        this.resilience = resilience;
        this.metrics = metrics;
        this.generalSerializer = generalSerializer;
        this.serializerPair = serializerPair;
        this.cacheNoOp = new PgCacheNoOp(name, PgCacheNoOp.Type.TEMPORARILY);

        var prop = properties.getCaches().get(name);
        this.ttlSeconds = prop != null && prop.getTtlSeconds() != null ? prop.getTtlSeconds() : properties.getDefaultTtlSeconds();
        this.asyncGetTimeout = properties.getAsyncGetTimeout();
        this.asyncGetWithLoaderTimeout = properties.getAsyncGetWithLoaderTimeout();

    }

    /** {@inheritDoc} */
    @Override
    @Nonnull
    public String getName() {
        return name;
    }

    /** {@inheritDoc} */
    @Override
    @Nonnull
    public Object getNativeCache() {
        return store;
    }

    /** {@inheritDoc} */
    @Override
    public ValueWrapper get(@Nonnull Object key) {
        var keyEntry = trackFailure(() -> keyToKeyEntry(key));
        return resilience.execute(() -> trackFailure(() -> getInternal(keyEntry)), () -> getCacheNoOp().get(key));
    }

    /** {@inheritDoc} */
    @Override
    public <T> T get(@Nonnull Object key, Class<T> type) {
        var keyEntry = trackFailure(() -> keyToKeyEntry(key));
        return resilience.execute(() -> trackFailure(() -> getInternal(keyEntry, type)), () -> getCacheNoOp().get(key, type));
    }

    /** {@inheritDoc} */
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
            safelyRecordMetric(metrics::fail);
            throw new ValueRetrievalException(key, valueLoader, e);
        }
        put(key, value);
        return value;
    }

    /** {@inheritDoc} */
    @Override
    public void put(@Nonnull Object key, Object value) {
        var keyEntry = trackFailure(() -> keyToKeyEntry(key));
        var executor = executorHolder.getWriteExecutor();
        log.debug(Constants.MARKER, "About to put value with key [{}] to cache [{}]", key, name);
        executeAsync(executor, "put", () -> resilience.execute(() -> trackFailure(() -> putInternal(keyEntry, value)), () -> getCacheNoOp().put(key, value)));
    }

    /** {@inheritDoc} */
    @Override
    public void evict(@Nonnull Object key) {
        var keyEntry = trackFailure(() -> keyToKeyEntry(key));
        var executor = executorHolder.getWriteExecutor();
        log.debug(Constants.MARKER, "About to evict value with key [{}] from cache [{}]", key, name);
        executeAsync(executor, "evict", () -> resilience.execute(() -> trackFailure(() -> evictInternal(keyEntry)), () -> getCacheNoOp().evict(key)));
    }

    /** {@inheritDoc} */
    @Override
    public void clear() {
        var executor = executorHolder.getClearExecutor();
        log.debug(Constants.MARKER, "About to clear cache [{}]", name);
        executeAsync(executor, "clear", () -> resilience.execute(() -> trackFailure(() -> {
            store.clear(name);
            safelyRecordMetric(metrics::clear);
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
     * @param key cache key
     * @param valueLoader asynchronous value loader
     * @param <T> value type
     * @return a future completed with the cached or loaded value
     */
    @Override
    public <T> CompletableFuture<T> retrieve(Object key, Supplier<CompletableFuture<T>> valueLoader) {
        Callable<T> valueCallable = () -> valueLoader.get().get();
        return CompletableFuture.supplyAsync(() -> get(key, valueCallable)).orTimeout(asyncGetWithLoaderTimeout, TimeUnit.SECONDS);
    }

    /** {@inheritDoc} */
    @Override
    public void evictExpired(int limit) {
        var executor = executorHolder.getWriteExecutor();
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
            safelyRecordMetric(metrics::fail);
            log.warn(Constants.MARKER, "Asynchronous cache operation [{}] for cache [{}] rejected; operation was skipped", operation, name, e);
        }
    }

    /**
     * Reads and deserializes a cache entry using the key's declared type.
     *
     * @param keyEntry cache key and declared value type
     * @return a wrapper around the cached value, or {@code null} if absent
     */
    protected ValueWrapper getInternal(KeyEntry keyEntry) {
        CacheEntry data = getCacheEntry(keyEntry);
        if (data == null) {
            return null;
        } else if (data.value() == null) {
            return () -> null;
        } else {
            Object value = deserializeValue(data.value(), keyEntry.type());
            return () -> value;
        }
    }

    /**
     * Reads and deserializes a cache entry to the requested class.
     *
     * @param keyEntry cache key
     * @param type requested value class
     * @param <T> value type
     * @return the cached value, or {@code null} if absent
     */
    protected <T> T getInternal(KeyEntry keyEntry, Class<T> type) {
        CacheEntry data = getCacheEntry(keyEntry);
        if (data == null || data.value() == null) {
            return null;
        } else {
            return deserializeValue(data.value(), type);
        }
    }

    /**
     * Serializes and stores a value under the normalized key.
     *
     * @param keyEntry cache key
     * @param value value to store
     */
    protected void putInternal(KeyEntry keyEntry, Object value) {
        byte[] normalizedKey = normalizeKey(keyEntry);
        Long longKey = generateKey(normalizedKey);

        byte[] serializedValue = serializeValue(value);

        var entry = CacheEntry.builder()
                              .normalizedKey(normalizedKey)
                              .value(serializedValue)
                              .build();

        store.put(longKey, entry, ttlSeconds, name);
    }

    /**
     * Removes the entry identified by the normalized key.
     *
     * @param keyEntry cache key
     */
    protected void evictInternal(KeyEntry keyEntry) {
        byte[] normalizedKey = normalizeKey(keyEntry);
        Long longKey = generateKey(normalizedKey);
        int removedCount = store.remove(longKey, name);
        safelyRecordMetric(() -> metrics.evict(removedCount));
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
     * Converts a key to its internal representation.
     *
     * @param key cache key
     * @return internal key with its declared type and raw value
     */
    protected KeyEntry keyToKeyEntry(Object key) {
        if (key instanceof KeyEntry keyEntry) {
            return keyEntry;
        } else if (this.serializerPair != null) {
            return KeyEntry.builder()
                           .rawKey(key)
                           .type(null)
                           .build();
        } else {
            throw new PgCacheKeyException(key);
        }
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
     * @param keyEntry internal key
     * @return normalized key bytes
     */
    protected byte[] normalizeKey(KeyEntry keyEntry) {
        return serializeKey(keyEntry.rawKey());
    }

    /**
     * Loads an entry and verifies that its full normalized key matches.
     *
     * @param key internal key
     * @return matching entry, or {@code null} if absent or a hash collision occurred
     */
    protected CacheEntry getCacheEntry(KeyEntry key) {
        byte[] normalizedKey = normalizeKey(key);
        Long longKey = generateKey(normalizedKey);

        CacheEntry data = store.get(longKey, name);
        if (data == null || !Arrays.equals(data.normalizedKey(), normalizedKey)) {
            safelyRecordMetric(metrics::miss);
            return null;
        }
        safelyRecordMetric(metrics::hit);
        return data;
    }

    /**
     * Deserializes a cached value using the configured serializer.
     *
     * @param value serialized value
     * @param type declared value type
     * @param <T> value type
     * @return deserialized value
     */
    @SuppressWarnings("unchecked")
    protected <T> T deserializeValue(byte[] value, Type type) {
        if (serializerPair != null) {
            var ser = serializerPair.valueSerializer();
            return (T) ser.deserialize(value);
        } else {
            return generalSerializer.deserialize(value, type);
        }
    }

    /**
     * Serializes a value using the configured serializer.
     *
     * @param value value to serialize
     * @return serialized value
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected byte[] serializeValue(Object value) {
        if (serializerPair != null) {
            PgCacheSerializer ser = serializerPair.valueSerializer();
            return ser.serializeValue(value);
        } else {
            return generalSerializer.serialize(value);
        }
    }

    /**
     * Serializes a key using the configured key serializer.
     *
     * @param value raw key
     * @return serialized key
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected byte[] serializeKey(Object value) {
        if (serializerPair != null) {
            PgCacheSerializer ser = serializerPair.keySerializer();
            return ser.serializeValue(value);
        } else {
            return generalSerializer.serialize(value);
        }
    }

    private <T> T trackFailure(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (RuntimeException e) {
            safelyRecordMetric(metrics::fail);
            throw e;
        }
    }

    private void trackFailure(Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException e) {
            safelyRecordMetric(metrics::fail);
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
