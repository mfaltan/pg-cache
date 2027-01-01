package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.List;

/**
 * Batch of cache eviction requests.
 *
 * @param entries eviction requests in this batch
 */
@Builder
public record PgBatchEvict(
        List<PgBatchEvictEntry> entries) {
}