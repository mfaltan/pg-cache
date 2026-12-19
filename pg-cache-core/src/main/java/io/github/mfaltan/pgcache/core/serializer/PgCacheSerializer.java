package io.github.mfaltan.pgcache.core.serializer;

public interface PgCacheSerializer<V> {

    /**
     * Serializes a value to bytes.
     *
     * @param value value to serialize
     * @return serialized value
     */
    byte[] serializeValue(V value);

    /**
     * Deserializes bytes to a value.
     *
     * @param bytes serialized value
     * @return deserialized value
     */
    V deserialize(byte[] bytes);
}
