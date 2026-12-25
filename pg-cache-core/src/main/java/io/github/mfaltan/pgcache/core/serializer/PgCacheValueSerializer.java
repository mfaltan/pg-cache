package io.github.mfaltan.pgcache.core.serializer;

public interface PgCacheValueSerializer<V> {

    /**
     * Serializes a cache value to bytes.
     *
     * @param value cache value
     * @return serialized value
     */
    byte[] serializeValue(V value);

    /**
     * Deserializes bytes to a cache value.
     *
     * @param bytes serialized value
     * @return deserialized value
     */
    V deserialize(byte[] bytes);
}
