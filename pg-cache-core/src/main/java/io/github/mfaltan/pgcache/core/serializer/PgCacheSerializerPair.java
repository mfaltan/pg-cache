package io.github.mfaltan.pgcache.core.serializer;

import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

public record PgCacheSerializerPair(@Nullable PgCacheKeySerializer keySerializer, PgCacheValueSerializer<?> valueSerializer) {

    public PgCacheSerializerPair {
        requireNonNull(valueSerializer, "valueSerializer must not be null");
    }
}
