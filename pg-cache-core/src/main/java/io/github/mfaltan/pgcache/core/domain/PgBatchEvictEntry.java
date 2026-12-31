package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

@Builder
public record PgBatchEvictEntry(String name, Long key, PgBatchMetrics metrics) implements PgBatchMetricsHolder{
}