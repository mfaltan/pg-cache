package io.github.mfaltan.pgcache.example.client;

import io.github.mfaltan.pgcache.example.Constants;
import io.github.mfaltan.pgcache.example.dto.CacheRequest;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

import static io.github.mfaltan.pgcache.common.Constants.MARKER;

@Component
@Slf4j
public class ExternalClient {

    /**
     * Generates UUID data for a cache entry keyed by age and name.
     *
     * @param age  age key
     * @param name name key
     * @return generated UUIDs
     */
    @Cacheable(cacheManager = "pgCacheManager", value = Constants.CACHE_1, key = "#p0 + '-' + #p1")
    public List<UUID> getData(int age, String name) {
        log.info(MARKER, "Getting new data for age [{}] and name [{}]", age, name);
        int count = ThreadLocalRandom.current().nextInt(1, 11);

        return (count == 0) ? null : IntStream.range(0, count)
                        .mapToObj(ExternalClient::getUuid)
                        .toList();
    }

    /**
     * Generates UUID data for a cache entry keyed by the request.
     *
     * @param cacheRequest cache key fields
     * @return generated UUIDs
     */
    @Cacheable(cacheManager = "pgCacheManager", value = Constants.CACHE_2)
    public List<UUID> getData(CacheRequest cacheRequest) {
        log.info(MARKER, "Getting new data for [{}]", cacheRequest);

        int count = ThreadLocalRandom.current().nextInt(1, 11);

        return IntStream.range(0, count)
                        .mapToObj(ExternalClient::getUuid)
                        .toList();
    }

    /**
     * Generates UUID data for a cache entry keyed by two age values.
     * <p>
     * Replace simpleCacheManager to PgCacheManager to test behaviour of unconfigured cache
     *
     * @param age  first age key
     * @param age2 second age key
     * @return generated UUIDs
     */
    @Cacheable(cacheManager = "simpleCacheManager", value = Constants.CACHE_3)
    public List<UUID> getData(int age, int age2) {
        log.info(MARKER, "Getting new data for [{}, {}]", age, age2);

        int count = ThreadLocalRandom.current().nextInt(1, 11);

        return IntStream.range(0, count)
                        .mapToObj(ExternalClient::getUuid)
                        .toList();
    }

    private static @Nullable UUID getUuid(int i) {
        return i == 0 ? null : UUID.randomUUID();
    }
}