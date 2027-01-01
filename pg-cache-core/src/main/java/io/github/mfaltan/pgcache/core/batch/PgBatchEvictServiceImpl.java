package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.common.PgCacheProperties;
import io.github.mfaltan.pgcache.core.domain.PgBatchEvict;
import io.github.mfaltan.pgcache.core.domain.PgBatchEvictEntry;
import io.github.mfaltan.pgcache.core.executor.PgCacheExecutorHolder;
import io.github.mfaltan.pgcache.core.store.PgCacheStorage;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Queues eviction entries and dispatches eviction batches to the configured executor.
 */
@Slf4j
public class PgBatchEvictServiceImpl extends AbstractPgBatchService<PgBatchEvictEntry> implements PgBatchEvictService {

    /**
     * Creates an eviction batch service.
     *
     * @param executorHolder executor owner
     * @param executorService queue-worker executor
     * @param store cache storage implementation
     * @param asyncProperties eviction batch-drain configuration
     */
    public PgBatchEvictServiceImpl(PgCacheExecutorHolder executorHolder,
                                   ExecutorService executorService,
                                   PgCacheStorage store,
                                   PgCacheProperties.AsyncProperties asyncProperties) {
        super(executorHolder, executorService, store, asyncProperties.getEvictDrainSize());
    }

    @Override
    protected void processEntries(List<PgBatchEvictEntry> entries) {
        var batch = PgBatchEvict.builder()
                                .entries(entries)
                                .build();
        executeBatch(executorHolder.getEvictExecutor(), () -> store.processEvict(batch),
                () -> entries.forEach(entry -> failBatchMetrics(entry, 1)));
    }
}
