package io.github.mfaltan.pgcache.core.executor;

import java.util.concurrent.Executor;

public interface CacheExecutorHolder {

    /**
     * Returns the executor used for asynchronous cache writes.
     *
     * @return write executor
     */
    Executor getWriteExecutor();

    /**
     * Returns the executor used for asynchronous cache clears.
     *
     * @return clear executor
     */
    Executor getClearExecutor();
}
