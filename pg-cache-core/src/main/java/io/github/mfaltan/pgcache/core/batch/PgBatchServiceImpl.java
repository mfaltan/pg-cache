package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.core.domain.PgBatchEvictEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchReadEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchStoreEntry;
import lombok.RequiredArgsConstructor;

/**
 * Routes typed batch entries to the read, store, and eviction services.
 */
@RequiredArgsConstructor
public class PgBatchServiceImpl implements PgBatchService {
    private final PgBatchReadService pgBatchReadService;
    private final PgBatchStoreService pgBatchStoreService;
    private final PgBatchEvictService pgBatchEvictService;

    @Override
    public void add(PgBatchReadEntry entry) {
        pgBatchReadService.add(entry);
    }

    @Override
    public void add(PgBatchStoreEntry entry) {
        pgBatchStoreService.add(entry);
    }

    @Override
    public void add(PgBatchEvictEntry entry) {
        pgBatchEvictService.add(entry);
    }
}
