package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.core.domain.PgBatchStoreEntry;

public interface PgBatchStoreService {
    void add(PgBatchStoreEntry entry);
}
