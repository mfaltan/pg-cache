package io.github.mfaltan.pgcache.core.serializer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Type;

@RequiredArgsConstructor
@Slf4j
public class PgCacheGeneralSerializerNoOp implements PgCacheGeneralSerializer {

    /**
     * Unsupported by this no-op serializer.
     *
     * @param value value to serialize
     * @return never returns
     * @throws UnsupportedOperationException always
     */
    @Override
    public byte[] serialize(Object value) {
       throw new UnsupportedOperationException();
    }

    /**
     * Unsupported by this no-op serializer.
     *
     * @param bytes serialized value
     * @param type target class
     * @param <T> target type
     * @return never returns
     * @throws UnsupportedOperationException always
     */
    @Override
    public <T> T deserialize(byte[] bytes, Class<T> type) {
        throw new UnsupportedOperationException();
    }

    /**
     * Unsupported by this no-op serializer.
     *
     * @param bytes serialized value
     * @param type target type
     * @param <T> target type
     * @return never returns
     * @throws UnsupportedOperationException always
     */
    @Override
    public <T> T deserialize(byte[] bytes, Type type) {
        throw new UnsupportedOperationException();
    }
}
