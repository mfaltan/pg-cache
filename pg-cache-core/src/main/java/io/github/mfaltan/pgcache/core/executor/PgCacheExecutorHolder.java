package io.github.mfaltan.pgcache.core.executor;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.common.PgCacheProperties.AsyncProperties;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Slf4j
@RequiredArgsConstructor
public class PgCacheExecutorHolder implements CacheExecutorHolder {

    private static final Executor SYNC_EXECUTOR = Runnable::run;

    private final AsyncProperties asyncProperties;
    private final TaskDecorator taskDecorator;

    private ThreadPoolTaskExecutor writeExecutor;
    private ThreadPoolTaskExecutor clearExecutor;

    /**
     * Initializes the asynchronous executors when asynchronous operation is enabled.
     */
    @PostConstruct
    public void initialize() {
        if (asyncProperties.isEnabled()) {
            log.info(Constants.MARKER, "Initializing write executor service");
            writeExecutor = createExecutor(asyncProperties.getWriteThreads(), asyncProperties.getWriteQueue());
            log.info(Constants.MARKER, "Initializing clear executor service");
            clearExecutor = createExecutor(asyncProperties.getClearThreads(), asyncProperties.getClearQueue());
        }
    }

    /**
     * Shuts down any executors created during initialization.
     */
    @PreDestroy
    public void destroy() {
        if (writeExecutor != null) {
            log.info(Constants.MARKER, "Shutting down write executor service");
            shutdownExecutor(writeExecutor);
        }

        if (clearExecutor != null) {
            log.info(Constants.MARKER, "Shutting down clear executor service");
            shutdownExecutor(clearExecutor);
        }
    }

    /** {@inheritDoc} */
    @Override
    public Executor getWriteExecutor() {
        if (writeExecutor != null) {
            log.debug(Constants.MARKER, "Using asynchronous approach to write to the cache");
            return writeExecutor;
        } else {
            log.debug(Constants.MARKER, "Using synchronous approach to write to the cache");
            return SYNC_EXECUTOR;
        }
    }

    /** {@inheritDoc} */
    @Override
    public Executor getClearExecutor() {
        if (clearExecutor != null) {
            log.debug(Constants.MARKER, "Using asynchronous approach to clear the cache");
            return clearExecutor;
        } else {
            log.debug(Constants.MARKER, "Using synchronous approach to clear the cache");
            return SYNC_EXECUTOR;
        }
    }

    private ThreadPoolTaskExecutor createExecutor(int threads, int queue) {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(threads);
        ex.setMaxPoolSize(threads);
        ex.setQueueCapacity(queue);
        setTaskDecorator(ex);
        initializeExecutor(ex);
        return ex;
    }

    /**
     * Applies the configured task decorator to the executor.
     *
     * @param ex executor to configure
     */
    protected void setTaskDecorator(ThreadPoolTaskExecutor ex) {
        ex.setTaskDecorator(taskDecorator);
    }

    /**
     * Initializes the supplied executor.
     *
     * @param ex executor to initialize
     */
    protected void initializeExecutor(ThreadPoolTaskExecutor ex) {
        ex.initialize();
    }

    /**
     * Shuts down the supplied executor.
     *
     * @param ex executor to shut down
     */
    protected void shutdownExecutor(ThreadPoolTaskExecutor ex) {
        ex.shutdown();
    }
}
