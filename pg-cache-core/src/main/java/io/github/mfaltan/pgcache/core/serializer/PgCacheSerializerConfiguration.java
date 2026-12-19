package io.github.mfaltan.pgcache.core.serializer;

import io.github.mfaltan.pgcache.core.exception.PgCacheSerializerConfigurationException;
import jakarta.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

public class PgCacheSerializerConfiguration {

    private final Map<String, PgCacheSerializerPair> serializerPairMap;

    PgCacheSerializerConfiguration(Map<String, PgCacheSerializerPair> serializerPairMap) {
        this.serializerPairMap = serializerPairMap;
    }

    /**
     * Returns the serializer pair for a cache, falling back to the default pair.
     *
     * @param name cache name
     * @return configured serializers
     * @throws PgCacheSerializerConfigurationException if neither cache-specific nor default serializers exist
     */
    public PgCacheSerializerPair getSerializerPair(String name) {
        var ret = this.serializerPairMap.get(name);
        if (ret == null) {
            ret = this.serializerPairMap.get(null);
        }
        if (ret == null) {
            throw new PgCacheSerializerConfigurationException(name);
        }
        return ret;
    }

    /**
     * Creates a builder for serializer configuration.
     *
     * @return a new serializer configuration builder
     */
    public static PgCachSerializerConfigurationBuilder builder() {
        return new PgCachSerializerConfigurationBuilder();
    }


    public static class PgCachSerializerConfigurationBuilder {
        private final Map<String, PgCacheSerializerPair> serializerPairMap = new HashMap<>();

        PgCachSerializerConfigurationBuilder() {
        }

        /**
         * Registers serializers for a cache, or as the default pair when {@code name} is {@code null}.
         *
         * @param name cache name, or {@code null} for the default serializers
         * @param keySerializer serializer for cache keys
         * @param valueSerializer serializer for cache values
         * @return this builder
         */
        public PgCachSerializerConfigurationBuilder serializerConfiguration(@Nullable String name,
                                                                            PgCacheSerializer<?> keySerializer,
                                                                            PgCacheSerializer<?> valueSerializer) {
            var pair = new PgCacheSerializerPair(keySerializer, valueSerializer);
            serializerPairMap.put(name, pair);
            return this;
        }

        /**
         * Builds the serializer configuration.
         *
         * @return configured serializer pairs
         */
        public PgCacheSerializerConfiguration build() {
            return new PgCacheSerializerConfiguration(this.serializerPairMap);
        }
    }
}
