package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.domain.PgBatchRead;
import io.github.mfaltan.pgcache.core.domain.PgBatchReadEntry;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.exception.PgCacheStoreException;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Queues read entries and dispatches read batches to the configured executor.
 */
@Slf4j
public class PgBatchReadServiceImpl extends AbstractPgBatchService<PgBatchReadEntry> implements PgBatchReadService {

    /**
     * Creates a read batch service.
     *
     * @param executorHolder executor owner
     * @param executorService queue-worker executor
     * @param store cache storage implementation
     * @param asyncProperties read batch-drain configuration
     */
    public PgBatchReadServiceImpl(PgCacheExecutorHolder executorHolder,
                                  ExecutorService executorService,
                                  PgCacheStorage store,
                                  PgCacheProperties.AsyncProperties asyncProperties) {
        super(executorHolder, executorService, store, asyncProperties.getReadDrainSize());
    }

    @Override
    protected void processEntries(List<PgBatchReadEntry> entries) {
        var batch = PgBatchRead.builder()
                               .entries(entries)
                               .build();
        executeBatch(executorHolder.getReadExecutor(), () -> store.processRead(batch), () -> entries.forEach(entry -> {
            if (!entry.value().isDone()) {
                entry.value().completeExceptionally(
                        new PgCacheStoreException("READ cache batch was rejected"));
            }
        }));
    }
}
