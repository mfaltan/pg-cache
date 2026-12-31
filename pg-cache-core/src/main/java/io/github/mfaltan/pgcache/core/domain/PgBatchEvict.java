package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.List;

@Builder
public record PgBatchEvict(
        List<PgBatchEvictEntry> entries) {
}