package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

/**
 * One cache upsert request in a batch.
 *
 * @param key hashed cache key
 * @param entry serialized key and value
 * @param ttlSeconds entry time-to-live
 * @param name cache name
 * @param metrics metric callbacks for this entry
 */
@Builder
public record PgBatchStoreEntry(Long key, CacheEntry entry, int ttlSeconds, String name, PgBatchMetrics metrics) implements PgBatchMetricsHolder{
}
