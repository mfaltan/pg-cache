package io.github.mfaltan.pgcache.core.serializer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.core.exception.PgCacheSerializationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PgCacheKeySerializerDefaultTest {

    private static final byte[] BYTES = {1, 2, 3};
    private static final String VALUE = "test";

    @InjectMocks
    private PgCacheKeySerializerDefault serializer;

    @Mock
    private ObjectMapper mapper;

    @Mock
    private JsonProcessingException jsonProcessingException;

    @Test
    void should_return_bytes_when_serialize() throws Exception {
        // GIVEN
        when(mapper.writeValueAsBytes(VALUE)).thenReturn(BYTES);

        // WHEN
        var actual = serializer.serializeKey(VALUE);

        // THEN
        assertThat(actual).isEqualTo(BYTES);
    }

    @Test
    void should_wrap_exception_when_serialize() throws Exception {
        // GIVEN
        when(mapper.writeValueAsBytes(VALUE)).thenThrow(jsonProcessingException);

        // WHEN + THEN
        assertThatThrownBy(() -> serializer.serializeKey(VALUE)).isInstanceOf(PgCacheSerializationException.class)
                                                                .hasCause(jsonProcessingException);
    }
}
