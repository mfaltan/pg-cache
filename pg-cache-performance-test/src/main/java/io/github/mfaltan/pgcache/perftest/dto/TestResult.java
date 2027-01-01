package io.github.mfaltan.pgcache.perftest.dto;

/**
 * Benchmark measurement result.
 *
 * @param totalMillis elapsed duration in milliseconds
 * @param opsPerSeconds measured operations per second
 */
public record TestResult(long totalMillis, double opsPerSeconds){}
