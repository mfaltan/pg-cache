package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

/**
 * One cache eviction request in a batch.
 *
 * @param name cache name
 * @param key hashed cache key
 * @param metrics metric callbacks for this entry
 */
@Builder
public record PgBatchEvictEntry(String name, Long key, PgBatchMetrics metrics) implements PgBatchMetricsHolder{
}