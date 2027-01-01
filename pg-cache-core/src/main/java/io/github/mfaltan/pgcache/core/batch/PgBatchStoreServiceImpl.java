package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.domain.PgBatchStore;
import io.github.mfaltan.pgcache.core.domain.PgBatchStoreEntry;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Queues store entries and dispatches store batches to the configured executor.
 */
@Slf4j
public class PgBatchStoreServiceImpl extends AbstractPgBatchService<PgBatchStoreEntry> implements PgBatchStoreService {

    /**
     * Creates a store batch service.
     *
     * @param executorHolder executor owner
     * @param executorService queue-worker executor
     * @param store cache storage implementation
     * @param asyncProperties store batch-drain configuration
     */
    public PgBatchStoreServiceImpl(PgCacheExecutorHolder executorHolder,
                                   ExecutorService executorService,
                                   PgCacheStorage store,
                                   PgCacheProperties.AsyncProperties asyncProperties) {
        super(executorHolder, executorService, store, asyncProperties.getStoreDrainSize());
    }

    @Override
    protected void processEntries(List<PgBatchStoreEntry> entries) {
        var batch = PgBatchStore.builder()
                                .entries(entries)
                                .build();
        executeBatch(executorHolder.getStoreExecutor(), () -> store.processStore(batch),
                () -> entries.forEach(entry -> failBatchMetrics(entry, 1)));
    }
}
