package io.github.mfaltan.pgcache.core.serializer;

import io.github.mfaltan.pgcache.core.exception.PgCacheSerializerConfigurationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class PgCacheSerializerConfigurationTest {

    private static final String CACHE_NAME = "users";

    private PgCacheSerializerConfiguration configuration;
    private Map<String, PgCacheSerializerPair> serializerPairMap;

    @Mock
    private PgCacheSerializerPair pgCacheSerializerPair;

    @Mock
    private PgCacheKeySerializer keySerializer;
    @Mock
    private PgCacheValueSerializer<?> valueSerializer;

    @BeforeEach
    void init() {
        serializerPairMap = new HashMap<>();
        configuration = new PgCacheSerializerConfiguration(serializerPairMap);
    }

    @AfterEach
    void verifyNoUnexpectedInteractions() {
        Mockito.verifyNoMoreInteractions(
                keySerializer, valueSerializer
        );
    }

    @Test
    void should_return_named_serializer_pair() {
        // GIVEN
        serializerPairMap.put(CACHE_NAME, pgCacheSerializerPair);

        // WHEN
        var actual = configuration.getSerializerPair(CACHE_NAME);

        // THEN
        assertThat(actual).isEqualTo(pgCacheSerializerPair);
    }

    @Test
    void should_throw_exception_because_no_pair() {
        // GIVEN
        var e = new PgCacheSerializerConfigurationException(CACHE_NAME);
        serializerPairMap.put("otherCacheName", pgCacheSerializerPair);

        // WHEN + THEN
        assertThatThrownBy(() -> configuration.getSerializerPair(CACHE_NAME)).isInstanceOf(PgCacheSerializerConfigurationException.class)
                                                                             .hasMessage(e.getMessage());
    }

    @Test
    void should_require_cache_name() {
        assertThatThrownBy(() -> PgCacheSerializerConfiguration.builder()
                                                               .serializerConfiguration(null, keySerializer, valueSerializer))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("cache name must not be null");
    }

    @Test
    void should_build_pair_without_custom_key_serializer() {
        var actual = PgCacheSerializerConfiguration.builder()
                                                   .serializerConfiguration(CACHE_NAME, valueSerializer)
                                                   .build();

        assertThat(actual.getSerializerPair(CACHE_NAME).keySerializer()).isNull();
        assertThat(actual.getSerializerPair(CACHE_NAME).valueSerializer()).isEqualTo(valueSerializer);
    }

    @Test
    void should_build_correctly() {
        // GIVEN
        var expectedPair = new PgCacheSerializerPair(keySerializer, valueSerializer);
        // WHEN
        var actual = PgCacheSerializerConfiguration.builder()
                                                   .serializerConfiguration(CACHE_NAME, keySerializer, valueSerializer)
                                                   .build();

        // THEN
        assertThat(actual).isNotNull();
        assertThat(actual.getSerializerPair(CACHE_NAME)).isEqualTo(expectedPair);
    }
}