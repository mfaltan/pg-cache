package io.github.mfaltan.pgcache.core.serializer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.core.exception.PgCacheSerializationException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PgCacheKeySerializerDefault implements PgCacheKeySerializer {

    private final ObjectMapper mapper;

    @Override
    public byte[] serializeKey(Object key) {
        try {
            return mapper.writeValueAsBytes(key);
        } catch (JsonProcessingException e) {
            throw new PgCacheSerializationException(e);
        }
    }
}
