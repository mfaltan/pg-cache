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

@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
@Slf4j
public abstract class AbstractPgBatchService<T> {
    private final BlockingQueue<T> batchEntryQueue = new java.util.concurrent.LinkedBlockingQueue<>();

    protected final PgCacheExecutorHolder executorHolder;
    private final ExecutorService executorService;
    protected final PgCacheStorage store;
    private final int drainBatchEntriesSize;

    private volatile boolean stopping = false;

    public void add(T entry) {
        batchEntryQueue.add(entry);
    }

    @PostConstruct
    void start() {
        executorService.submit(this::process);
    }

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

    protected abstract void processEntries(List<T> entries);
}
