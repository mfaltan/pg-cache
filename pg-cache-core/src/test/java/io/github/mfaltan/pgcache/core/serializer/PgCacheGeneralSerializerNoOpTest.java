package io.github.mfaltan.pgcache.core.serializer;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Type;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PgCacheGeneralSerializerNoOpTest {

    public static final byte[] BYTES = "value".getBytes();
    private final PgCacheGeneralSerializerNoOp serializer = new PgCacheGeneralSerializerNoOp();

    @Test
    void should_throw_unsupported_operation_exception_when_serialize() {
        assertThatThrownBy(() -> serializer.serialize("value")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void should_throw_unsupported_operation_exception_when_deserialize_with_class() {
        assertThatThrownBy(() -> serializer.deserialize(BYTES, String.class)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void should_throw_unsupported_operation_exception_when_deserialize_with_type_null() {
        Type t = null;
        assertThatThrownBy(() -> serializer.deserialize(BYTES, t)).isInstanceOf(UnsupportedOperationException.class);
    }
}