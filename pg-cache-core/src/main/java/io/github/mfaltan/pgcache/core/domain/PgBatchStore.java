package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.List;

@Builder
public record PgBatchStore(
        List<PgBatchStoreEntry> entries) {
}