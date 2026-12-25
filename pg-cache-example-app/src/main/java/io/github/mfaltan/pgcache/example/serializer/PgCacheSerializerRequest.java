package io.github.mfaltan.pgcache.example.serializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.core.serializer.PgCacheKeySerializer;
import io.github.mfaltan.pgcache.example.dto.CacheRequest;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class PgCacheSerializerRequest implements PgCacheKeySerializer {
    private final ObjectMapper mapper;

    /** {@inheritDoc} */
    @Override
    @SneakyThrows //just test purposes
    public byte[] serializeKey(Object key) {
        log.info("Called custom serializer.serialize");
        return mapper.writeValueAsBytes((CacheRequest) key);
    }
}
