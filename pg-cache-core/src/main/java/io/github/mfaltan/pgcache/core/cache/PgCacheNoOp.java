package io.github.mfaltan.pgcache.core.cache;

import io.github.mfaltan.pgcache.common.Constants;
import jakarta.annotation.Nonnull;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.Callable;

@RequiredArgsConstructor
@EqualsAndHashCode
@Slf4j
public class PgCacheNoOp implements PgCache {

    private final String name;
    private final Type type;

    /**
     * Returns this no-op cache's name.
     *
     * @return cache name
     */
    @Override
    @Nonnull
    public String getName() {
        return name;
    }

    /**
     * Returns this no-op cache instance.
     *
     * @return this cache
     */
    @Override
    @Nonnull
    public Object getNativeCache() {
        return this;
    }

    /**
     * Always returns {@code null}; no values are stored by this cache.
     *
     * @param key cache key
     * @return {@code null}
     */
    @Override
    public ValueWrapper get(@Nonnull Object key) {
        log.debug(Constants.MARKER, "Cache [{}] [{}] disabled, not getting value for key [{}]", name, type, key);
        return null;
    }

    /**
     * Always returns {@code null}; no values are stored by this cache.
     *
     * @param key cache key
     * @param type requested value class
     * @param <T> value type
     * @return {@code null}
     */
    @Override
    public <T> T get(@Nonnull Object key, Class<T> type) {
        log.debug(Constants.MARKER, "Cache [{}] [{}] disabled, not getting value for key [{}] and class [{}]", name, type, key, type);
        return null;
    }

    /**
     * Loads and returns a value without caching it.
     *
     * @param key cache key
     * @param valueLoader loader to invoke
     * @param <T> value type
     * @return value returned by the loader
     * @throws ValueRetrievalException if loading fails
     */
    @Override
    public <T> T get(@Nonnull Object key, @Nonnull Callable<T> valueLoader) {
        try {
            log.debug(Constants.MARKER, "Cache [{}] [{}] disabled, not getting value for key [{}], directly calling valueLoader", name, type, key);
            return valueLoader.call();
        } catch (Exception e) {
            throw new ValueRetrievalException(key, valueLoader, e);
        }
    }

    /**
     * Does nothing because this cache does not store values.
     *
     * @param key cache key
     * @param value value to ignore
     */
    @Override
    public void put(@Nonnull Object key, Object value) {
        log.debug(Constants.MARKER, "Cache [{}] [{}] disabled, not storing value for key [{}]", name, type, key);
    }

    /**
     * Does nothing because this cache does not store values.
     *
     * @param key cache key
     */
    @Override
    public void evict(@Nonnull Object key) {
        log.debug(Constants.MARKER, "Cache [{}] [{}] disabled, not evicting key [{}]", name, type, key);
    }

    /**
     * Does nothing because this cache does not store values.
     */
    @Override
    public void clear() {
        log.debug(Constants.MARKER, "Cache [{}] [{}] disabled, not clearing", name, type);
    }

    /**
     * Does nothing because this cache has no entries to expire.
     *
     * @param limit maximum entries to evict, ignored
     */
    @Override
    public void evictExpired(int limit) {
        log.debug(Constants.MARKER, "Cache [{}] [{}] disabled, not evicting [{}]", name, type, limit);
    }

    /**
     * Reason a cache bypasses storage.
     */
    public enum Type {
        /**
         * The cache is permanently disabled by configuration.
         */
        PERMANENTLY,
        /**
         * The cache is temporarily unavailable or is not configured.
         */
        TEMPORARILY
    }
}
