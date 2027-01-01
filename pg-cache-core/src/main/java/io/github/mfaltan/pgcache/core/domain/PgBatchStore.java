package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.List;

/**
 * Batch of cache upsert requests.
 *
 * @param entries store requests in this batch
 */
@Builder
public record PgBatchStore(
        List<PgBatchStoreEntry> entries) {
}