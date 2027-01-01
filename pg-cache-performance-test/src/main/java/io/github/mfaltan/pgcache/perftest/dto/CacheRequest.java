package io.github.mfaltan.pgcache.perftest.dto;

import lombok.Builder;

/**
 * Benchmark cache-key request.
 *
 * @param age first key value
 * @param age2 second key value
 * @param name name key value
 */
@Builder
public record CacheRequest(
        Integer age,
        Integer age2,
        String name
) {

}