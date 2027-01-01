package io.github.mfaltan.pgcache.example.dto;

import lombok.Builder;

/**
 * Request fields used to form example cache keys.
 *
 * @param age first age key
 * @param age2 optional second age key
 * @param name optional name key
 */
@Builder
public record CacheRequest(
        Integer age,
        Integer age2,
        String name
) {

}