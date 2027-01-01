package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.concurrent.CompletableFuture;

/**
 * One cache read request and its result future.
 *
 * @param name cache name
 * @param key hashed cache key
 * @param value future completed with the matching entry or {@code null}
 */
@Builder
public record PgBatchReadEntry(
        String name,
        Long key,
        CompletableFuture<CacheEntry> value) {
}