package io.github.mfaltan.pgcache.core.serializer;

import java.lang.reflect.Type;

public interface PgCacheGeneralSerializer {

    /**
     * Serializes a value to bytes.
     *
     * @param value value to serialize
     * @return serialized value
     */
    byte[] serialize(Object value);

    /**
     * Deserializes bytes to the requested class.
     *
     * @param bytes serialized value
     * @param type target class
     * @param <T> target type
     * @return deserialized value
     */
    <T> T deserialize(byte[] bytes, Class<T> type);

    /**
     * Deserializes bytes to the requested reflective type.
     *
     * @param bytes serialized value
     * @param type target type
     * @param <T> target type
     * @return deserialized value
     */
    <T> T deserialize(byte[] bytes, Type type);
}
