package io.github.mfaltan.pgcache.core.executor;

import java.util.concurrent.Executor;

public interface PgCacheExecutorHolder {

    /**
     * Returns the executor used for asynchronous cache reads.
     *
     * @return get executor
     */
    Executor getReadExecutor();

    /**
     * Returns the executor used for asynchronous cache writes.
     *
     * @return write executor
     */
    Executor getStoreExecutor();

    /**
     * Returns the executor used for asynchronous cache evictions.
     *
     * @return evict executor
     */
    Executor getEvictExecutor();

    /**
     * Returns the executor used for asynchronous cache evictions due to expirations.
     *
     * @return evict executor
     */
    Executor getEvictExpiredExecutor();

    /**
     * Returns the executor used for asynchronous cache clears.
     *
     * @return clear executor
     */
    Executor getClearExecutor();
}
