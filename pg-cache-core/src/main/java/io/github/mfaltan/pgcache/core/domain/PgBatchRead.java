package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.List;

@Builder
public record PgBatchRead(
        List<PgBatchReadEntry> entries) {
}