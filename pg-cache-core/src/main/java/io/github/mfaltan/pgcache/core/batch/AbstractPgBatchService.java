package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.common.Constants;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executor;
import org.springframework.core.task.TaskRejectedException;
import io.github.mfaltan.pgcache.core.domain.PgBatchMetricsHolder;

/**
 * Base queue and worker lifecycle for a typed batch operation.
 *
 * @param <T> batch entry type
 */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
@Slf4j
public abstract class AbstractPgBatchService<T> {
    private final BlockingQueue<T> batchEntryQueue = new java.util.concurrent.LinkedBlockingQueue<>();

    protected final PgCacheExecutorHolder executorHolder;
    private final ExecutorService executorService;
    protected final PgCacheStorage store;
    private final int drainBatchEntriesSize;

    private volatile boolean stopping = false;

    /**
     * Queues one entry for the next batch.
     *
     * @param entry entry to enqueue
     */
    public void add(T entry) {
        batchEntryQueue.add(entry);
    }

    /**
     * Starts the queue worker.
     */
    @PostConstruct
    void start() {
        executorService.submit(this::process);
    }

    /**
     * Stops the queue worker and waits briefly for termination.
     */
    @PreDestroy
    void shutdown() {
        stopping = true;
        executorService.shutdownNow();

        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                log.warn("PgBatchService worker did not terminate within 5 seconds");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Drains queued entries and dispatches them in batches.
     */
    protected void process() {
        while (!stopping && !Thread.currentThread().isInterrupted()) {
            try {
                T item = batchEntryQueue.take();
                List<T> entries = new ArrayList<>(drainBatchEntriesSize + 1);
                entries.add(item);
                batchEntryQueue.drainTo(entries, drainBatchEntriesSize);
                processEntries(entries);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        log.info(Constants.MARKER, "Batch worker terminated");
    }

    /**
     * Processes a batch of entries.
     *
     * @param entries entries to process
     */
    protected abstract void processEntries(List<T> entries);

    /**
     * Executes a batch and invokes a rejection callback when submission fails.
     *
     * @param executor executor used to submit the batch
     * @param task batch-processing task
     * @param onRejected callback for rejected submissions
     */
    protected void executeBatch(Executor executor, Runnable task, Runnable onRejected) {
        try {
            executor.execute(task);
        } catch (TaskRejectedException e) {
            onRejected.run();
            log.warn(Constants.MARKER, "Batch execution was rejected", e);
        }
    }

    /**
     * Safely records a batch failure metric.
     *
     * @param entry entry containing metric callbacks
     * @param count number of failures
     */
    protected static void failBatchMetrics(PgBatchMetricsHolder entry, int count) {
        try {
            entry.metrics().fail().accept(count);
        } catch (RuntimeException e) {
            log.warn("Failed to record batch failure metrics", e);
        }
    }
}
