package io.github.mfaltan.pgcache.core.executor;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.common.PgCacheProperties.AsyncProperties;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Creates and owns the executors used by asynchronous cache operations.
 */
@Slf4j
@RequiredArgsConstructor
public class PgCacheExecutorHolderImpl implements PgCacheExecutorHolder {

    private final AsyncProperties asyncProperties;

    private ThreadPoolTaskExecutor readExecutor;
    private ThreadPoolTaskExecutor storeExecutor;
    private ThreadPoolTaskExecutor clearExecutor;
    private ThreadPoolTaskExecutor evictExecutor;
    private ThreadPoolTaskExecutor evictExpiredExecutor;
    /**
     * Initializes the asynchronous executors.
     */
    @PostConstruct
    public void initialize() {
        log.info(Constants.MARKER, "Initializing read executor, with {} threads", asyncProperties.getReadThreads());
        readExecutor = createExecutor(asyncProperties.getReadThreads());
        log.info(Constants.MARKER, "Initializing store executor, with {} threads", asyncProperties.getStoreThreads());
        storeExecutor = createExecutor(asyncProperties.getStoreThreads());
        log.info(Constants.MARKER, "Initializing clear executor with {} threads", asyncProperties.getClearThreads());
        clearExecutor = createExecutor(asyncProperties.getClearThreads(), asyncProperties.getClearQueueSize());
        log.info(Constants.MARKER, "Initializing evict executor with {} threads", asyncProperties.getEvictThreads());
        evictExecutor = createExecutor(asyncProperties.getEvictThreads());
        log.info(Constants.MARKER, "Initializing evict expired executor with {} threads", asyncProperties.getEvictExpiredThreads());
        evictExpiredExecutor = createExecutor(asyncProperties.getEvictExpiredThreads(), asyncProperties.getEvictExpiredQueueSize());
    }

    /**
     * Shuts down any executors created during initialization.
     */
    @PreDestroy
    public void destroy() {

        if (readExecutor != null) {
            log.info(Constants.MARKER, "Shutting down read executor");
            shutdownExecutor(readExecutor);
        }

        if (storeExecutor != null) {
            log.info(Constants.MARKER, "Shutting down store executor");
            shutdownExecutor(storeExecutor);
        }

        if (clearExecutor != null) {
            log.info(Constants.MARKER, "Shutting down clear executor");
            shutdownExecutor(clearExecutor);
        }

        if (evictExecutor != null) {
            log.info(Constants.MARKER, "Shutting down evict executor");
            shutdownExecutor(evictExecutor);
        }

        if (evictExpiredExecutor != null) {
            log.info(Constants.MARKER, "Shutting down evict expired executor");
            shutdownExecutor(evictExpiredExecutor);
        }
    }

    /**
     * {@inheritDoc}
     */
    public Executor getReadExecutor() {
        return readExecutor;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Executor getStoreExecutor() {
        return storeExecutor;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Executor getEvictExecutor() {
        return evictExecutor;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Executor getEvictExpiredExecutor() {
        return evictExpiredExecutor;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Executor getClearExecutor() {
        return clearExecutor;
    }

    private ThreadPoolTaskExecutor createExecutor(int threads) {
       return createExecutor(threads, 0);
    }

    private ThreadPoolTaskExecutor createExecutor(int threads, int queueCapacity) {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(1);
        ex.setMaxPoolSize(threads);
        ex.setQueueCapacity(queueCapacity);
        ex.setWaitForTasksToCompleteOnShutdown(true);
        ex.setAwaitTerminationSeconds(5);
        ex.setRejectedExecutionHandler((task, executor) -> {
            try {
                executor.getQueue().put(task);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new TaskRejectedException("Interrupted while waiting for executor capacity", e);
            }
        });

        initializeExecutor(ex);
        return ex;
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
