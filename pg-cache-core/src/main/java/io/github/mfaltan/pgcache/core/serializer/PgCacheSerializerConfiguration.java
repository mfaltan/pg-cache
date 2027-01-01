package io.github.mfaltan.pgcache.core.serializer;

import io.github.mfaltan.pgcache.core.exception.PgCacheSerializerConfigurationException;

import java.util.HashMap;
import java.util.Map;

import static java.util.Objects.requireNonNull;

public class PgCacheSerializerConfiguration {

    private final Map<String, PgCacheSerializerPair> serializerPairMap;

    PgCacheSerializerConfiguration(Map<String, PgCacheSerializerPair> serializerPairMap) {
        this.serializerPairMap = serializerPairMap;
    }

    /**
     * Returns the serializers configured for a cache.
     *
     * @param name cache name
     * @return configured serializers
     * @throws PgCacheSerializerConfigurationException if the cache has no serializer configuration
     */
    public PgCacheSerializerPair getSerializerPair(String name) {
        var ret = this.serializerPairMap.get(name);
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
    public static PgCacheSerializerConfigurationBuilder builder() {
        return new PgCacheSerializerConfigurationBuilder();
    }

    public static class PgCacheSerializerConfigurationBuilder {
        private final Map<String, PgCacheSerializerPair> serializerPairMap = new HashMap<>();

        protected PgCacheSerializerConfigurationBuilder() {
        }

        /**
         * Registers serializers for a cache. The value serializer should retain the
         * concrete value type (including generic type information) it supports.
         *
         * @param name            cache name
         * @param keySerializer   serializer for cache keys
         * @param valueSerializer serializer for cache values
         * @return this builder
         */
        public PgCacheSerializerConfigurationBuilder serializerConfiguration(String name,
                                                                             PgCacheKeySerializer keySerializer,
                                                                             PgCacheValueSerializer<?> valueSerializer) {
            requireNonNull(name, "cache name must not be null");
            serializerPairMap.put(name, new PgCacheSerializerPair(keySerializer, valueSerializer));
            return this;
        }

        /**
         * Registers only the value serializer for a cache. The default key serializer is
         * used for this cache.
         *
         * @param name            cache name
         * @param valueSerializer serializer for cache values
         * @return this builder
         */
        public PgCacheSerializerConfigurationBuilder serializerConfiguration(String name,
                                                                             PgCacheValueSerializer<?> valueSerializer) {
            requireNonNull(name, "cache name must not be null");
            serializerPairMap.put(name, new PgCacheSerializerPair(null, valueSerializer));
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
