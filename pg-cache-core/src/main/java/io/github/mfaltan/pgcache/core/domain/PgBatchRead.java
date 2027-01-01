package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.List;

/**
 * Batch of cache read requests.
 *
 * @param entries read requests in this batch
 */
@Builder
public record PgBatchRead(
        List<PgBatchReadEntry> entries) {
}