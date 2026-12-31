package io.github.mfaltan.pgcache.core.domain;

import lombok.Builder;

import java.util.function.Consumer;

@Builder
public record PgBatchMetrics(Consumer<Integer> success, Consumer<Integer> fail, Consumer<Integer> collision) {
}
