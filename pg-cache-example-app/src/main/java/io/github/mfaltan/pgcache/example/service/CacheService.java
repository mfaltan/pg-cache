package io.github.mfaltan.pgcache.example.service;

import io.github.mfaltan.pgcache.example.Constants;
import io.github.mfaltan.pgcache.example.client.ExternalClient;
import io.github.mfaltan.pgcache.example.dto.CacheRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

import static io.github.mfaltan.pgcache.common.Constants.MARKER;

/**
 * Demonstrates cached reads and evictions through the example controllers.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CacheService {

    private final ExternalClient client;

    /**
     * Retrieves cached data using age and name as the cache key.
     *
     * @param age age key
     * @param name name key
     * @return cached or newly generated UUIDs
     */
    public List<UUID> getCache(int age, String name) {
        return client.getData(age, name);
    }

    /**
     * Evicts the entry keyed by age and name from the first cache.
     *
     * @param age age key
     * @param name name key
     */
    @CacheEvict(cacheManager = "pgCacheManager", value = Constants.CACHE_1, key = "#p0 + '-' + #p1")
    public void evictCache(int age, String name) {
        log.info(MARKER, "Age [{}] and name [{}] removed from cache1", age, name);
    }

    /**
     * Retrieves cached data using the request as the cache key.
     *
     * @param cacheRequest cache key fields
     * @return cached or newly generated UUIDs
     */
    public List<UUID> getCache(CacheRequest cacheRequest) {
        return client.getData(cacheRequest);
    }

    /**
     * Evicts the entry identified by the request from the second cache.
     *
     * @param cacheRequest cache key fields
     */
    @CacheEvict(cacheManager = "pgCacheManager", value = Constants.CACHE_2)
    public void evictCache(CacheRequest cacheRequest) {
        log.info(MARKER, "[{}] removed from cache2", cacheRequest);

    }

    /**
     * Retrieves cached data using both age values as the cache key.
     *
     * @param age first age key
     * @param age2 second age key
     * @return cached or newly generated UUIDs
     */
    public List<UUID> getCache(int age, int age2) {
        return client.getData(age, age2);
    }

    /**
     * Evicts the entry identified by two age values from the third cache.
     *
     * @param age1 first age key
     * @param age2 second age key
     */
    @CacheEvict(cacheManager = "simpleCacheManager", value = Constants.CACHE_3)
    public void evictCache(int age1, int age2) {
        log.info(MARKER, "[{}, {}] removed from cache3", age1, age2);
    }

    /**
     * Clears the whole cache entries managed by this service.
     */
    @CacheEvict(cacheManager = "pgCacheManager", value = {Constants.CACHE_1, Constants.CACHE_4}, allEntries = true)
    public void clearCache() {
        log.info(MARKER, "Cache1 (and Cache 4) cleared");
    }
}
