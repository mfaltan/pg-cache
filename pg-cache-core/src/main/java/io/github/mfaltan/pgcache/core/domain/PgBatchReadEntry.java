package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.concurrent.CompletableFuture;

@Builder
public record PgBatchReadEntry(
        String name,
        Long key,
        CompletableFuture<CacheEntry> value) {
}