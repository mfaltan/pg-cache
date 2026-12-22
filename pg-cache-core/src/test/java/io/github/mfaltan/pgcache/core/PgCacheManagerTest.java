package io.github.mfaltan.pgcache.core;

import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.cache.PgCache;
import io.github.mfaltan.pgcache.core.cache.PgCacheFactory;
import io.github.mfaltan.pgcache.core.cache.PgCacheNoOp;
import io.github.mfaltan.pgcache.metrics.PgCacheMetrics;
import io.github.mfaltan.pgcache.metrics.PgCacheMetricsFactory;
import io.github.mfaltan.pgcache.resilience.CacheResilience;
import io.github.mfaltan.pgcache.resilience.CacheResilienceFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static io.github.mfaltan.pgcache.core.cache.PgCacheNoOp.Type.PERMANENTLY;
import static io.github.mfaltan.pgcache.core.cache.PgCacheNoOp.Type.TEMPORARILY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PgCacheManagerTest {

    private static final String CACHE_NAME_1 = "cacheName1";
    private static final String TRACE_ID_KEY = "traceIdKey";
    private static final UUID TRACE_ID_VALUE = new UUID(1L, 1L);
    private static final int CLEANUP_LIMIT = 100;

    @InjectMocks
    private PgCacheManager cacheManager;

    @Mock
    private PgCacheFactory pgCacheFactory;
    @Mock
    private CacheResilienceFactory cacheResilienceFactory;
    @Mock
    private PgCacheMetricsFactory pgCacheMetricsFactory;
    @Mock
    private PgCacheMetrics pgCacheMetrics;
    @Mock
    private PgCacheProperties properties;
    @Mock
    private PgCache cache1;
    @Mock
    private CacheResilience cacheResilience;

    @AfterEach
    void verifyNoUnexpectedInteractions() {
        Mockito.verifyNoMoreInteractions(
                pgCacheFactory,
                cacheResilienceFactory,
                pgCacheMetricsFactory,
                pgCacheMetrics,
                properties,
                cache1);
    }

    @Test
    void should_not_crash_when_init() {
        //GIVEN
        when(properties.getCaches()).thenReturn(Map.of());

        //WHEN + THEN
        assertThatCode(() -> cacheManager.init()).doesNotThrowAnyException();
        verify(properties).getCaches();
    }

    @Test
    void should_return_unmodifiable_cache_names() {
        //GIVEN
        PgCacheManager spiedManager = spy(cacheManager);
        when(spiedManager.getCaches()).thenReturn(Map.of(CACHE_NAME_1, cache1));
        var expected = Set.of(CACHE_NAME_1);

        //WHEN + THEN
        var actual = spiedManager.getCacheNames();
        assertThatThrownBy(() -> actual.add("something")).isInstanceOf(UnsupportedOperationException.class);
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void should_return_found_cache() {
        //GIVEN
        PgCacheManager spiedManager = spy(cacheManager);
        when(spiedManager.getCaches()).thenReturn(Map.of(CACHE_NAME_1, cache1));

        //WHEN
        var actual = spiedManager.getCache(CACHE_NAME_1);

        //THEN
        assertThat(actual).isEqualTo(cache1);
    }

    @Test
    void should_initialize_configured_caches_at_startup() {
        //GIVEN
        var enabledCacheProperties = new PgCacheProperties.CacheProperties();
        var disabledCacheProperties = new PgCacheProperties.CacheProperties();
        disabledCacheProperties.setDisabled(true);
        when(properties.getCaches()).thenReturn(Map.of(
                CACHE_NAME_1, enabledCacheProperties,
                "disabledCache", disabledCacheProperties));
        when(cacheResilienceFactory.create(CACHE_NAME_1)).thenReturn(cacheResilience);
        when(pgCacheMetricsFactory.create(CACHE_NAME_1)).thenReturn(pgCacheMetrics);
        when(pgCacheFactory.createCache(CACHE_NAME_1, cacheResilience, pgCacheMetrics)).thenReturn(cache1);

        //WHEN
        cacheManager.init();

        //THEN
        assertThat(cacheManager.getCaches()).isEqualTo(Map.of(
                CACHE_NAME_1, cache1,
                "disabledCache", new PgCacheNoOp("disabledCache", PERMANENTLY)));
        verify(properties).getCaches();
        verify(cacheResilienceFactory).create(CACHE_NAME_1);
        verify(pgCacheMetricsFactory).create(CACHE_NAME_1);
        verify(pgCacheFactory).createCache(CACHE_NAME_1, cacheResilience, pgCacheMetrics);
    }

    @Test
    void should_continue_when_metrics_factory_fails() {
        when(properties.getCaches()).thenReturn(Map.of(CACHE_NAME_1, new PgCacheProperties.CacheProperties()));
        when(cacheResilienceFactory.create(CACHE_NAME_1)).thenReturn(cacheResilience);
        when(pgCacheMetricsFactory.create(CACHE_NAME_1)).thenThrow(new IllegalStateException("metrics unavailable"));
        when(pgCacheFactory.createCache(
                eq(CACHE_NAME_1),
                eq(cacheResilience),
                any())).thenReturn(cache1);

        assertThatCode(cacheManager::init).doesNotThrowAnyException();

        verify(pgCacheFactory).createCache(
                eq(CACHE_NAME_1),
                eq(cacheResilience),
                any());
    }

    @Test
    void should_fail_startup_when_configured_cache_cannot_be_initialized() {
        //GIVEN
        when(properties.getCaches()).thenReturn(Map.of(CACHE_NAME_1, new PgCacheProperties.CacheProperties()));
        when(cacheResilienceFactory.create(CACHE_NAME_1)).thenReturn(cacheResilience);
        when(pgCacheMetricsFactory.create(CACHE_NAME_1)).thenReturn(pgCacheMetrics);
        var exception = new IllegalStateException("database unavailable");
        when(pgCacheFactory.createCache(CACHE_NAME_1, cacheResilience, pgCacheMetrics)).thenThrow(exception);

        //WHEN + THEN
        assertThatThrownBy(() -> cacheManager.init()).isSameAs(exception);
        assertThat(cacheManager.getCaches()).isNull();
        verify(properties).getCaches();
        verify(cacheResilienceFactory).create(CACHE_NAME_1);
        verify(pgCacheMetricsFactory).create(CACHE_NAME_1);
        verify(pgCacheFactory).createCache(CACHE_NAME_1, cacheResilience, pgCacheMetrics);
    }

    @Test
    void should_return_noop_for_unconfigured_cache() {
        //GIVEN
        PgCacheManager spiedManager = spy(cacheManager);
        when(spiedManager.getCaches()).thenReturn(Map.of());

        //WHEN
        var actual = spiedManager.getCache(CACHE_NAME_1);

        //THEN
        assertThat(actual).isEqualTo(new PgCacheNoOp(CACHE_NAME_1, TEMPORARILY));
        assertThat(spiedManager.getCaches()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void should_execute_cleanup(boolean enabled) {
        //GIVEN
        PgCacheManager spiedManager = spy(cacheManager);

        when(properties.getTraceIdKey()).thenReturn(TRACE_ID_KEY);
        when(properties.isCleanupEnabled()).thenReturn(enabled);
        if (enabled) {
            when(spiedManager.getCaches()).thenReturn(Map.of(CACHE_NAME_1, cache1));
        }

        //WHEN + THEN
        try (MockedStatic<MDC> mockedMDC = Mockito.mockStatic(MDC.class);
             MockedStatic<UUID> mockedUUID = Mockito.mockStatic(UUID.class)) {

            mockedUUID.when(UUID::randomUUID).thenReturn(TRACE_ID_VALUE);

            if (enabled) {
                when(properties.getCleanupLimit()).thenReturn(CLEANUP_LIMIT);
            }

            spiedManager.cleanupJob();

            if (enabled) {
                verify(cache1).evictExpired(CLEANUP_LIMIT);
            }

            mockedMDC.verify(() -> MDC.put(TRACE_ID_KEY, TRACE_ID_VALUE.toString()));
            mockedMDC.verify(MDC::clear);
        }
    }
}