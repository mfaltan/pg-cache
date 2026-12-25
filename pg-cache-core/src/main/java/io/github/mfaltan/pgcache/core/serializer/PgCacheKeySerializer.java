package io.github.mfaltan.pgcache.core.serializer;

public interface PgCacheKeySerializer {

    /**
     * Serializes a cache key to bytes.
     *
     * @param key cache key
     * @return serialized key
     */
    byte[] serializeKey(Object key);
}
