package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.function.Consumer;

/**
 * Metric callbacks associated with a batch entry.
 *
 * @param success callback for successful operations
 * @param fail callback for failed operations
 * @param collision callback for hash-collision operations
 */
@Builder
public record PgBatchMetrics(Consumer<Integer> success, Consumer<Integer> fail, Consumer<Integer> collision) {
}
