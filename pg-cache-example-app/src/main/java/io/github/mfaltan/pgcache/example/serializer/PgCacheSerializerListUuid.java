package io.github.mfaltan.pgcache.example.serializer;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mfaltan.pgcache.core.serializer.PgCacheValueSerializer;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

@Slf4j
public class PgCacheSerializerListUuid implements PgCacheValueSerializer<List<UUID>> {
    private final ObjectMapper mapper;
    private final JavaType valueType;

    public PgCacheSerializerListUuid(ObjectMapper mapper) {
        this.mapper = mapper;
        this.valueType = mapper.getTypeFactory()
                               .constructCollectionType(List.class, UUID.class);
    }

    /** {@inheritDoc} */
    @Override
    @SneakyThrows //just test purposes
    public byte[] serializeValue(List<UUID> value) {
        log.info("Called custom serializer.serialize");
        return mapper.writeValueAsBytes(value);
    }

    /** {@inheritDoc} */
    @Override
    @SneakyThrows //just test purposes
    public List<UUID> deserialize(byte[] bytes) {
        log.info("Called custom serializer.deserialize");
        return mapper.readValue(bytes, valueType);
    }
}
