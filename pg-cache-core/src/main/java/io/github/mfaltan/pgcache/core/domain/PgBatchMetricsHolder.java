package io.github.mfaltan.pgcache.core.domain;

/**
 * Provides metric callbacks for a batch entry.
 */
public interface PgBatchMetricsHolder {
    /**
     * Returns metric callbacks associated with this entry.
     *
     * @return success, failure, and collision callbacks
     */
    PgBatchMetrics metrics();
}
