package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

@Builder
public record PgBatchStoreEntry(Long key, CacheEntry entry, int ttlSeconds, String name, PgBatchMetrics metrics) implements PgBatchMetricsHolder{
}
