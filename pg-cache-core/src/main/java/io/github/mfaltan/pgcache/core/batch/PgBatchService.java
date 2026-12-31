package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.core.domain.PgBatchEvictEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchReadEntry;
import io.github.mfaltan.pgcache.core.domain.PgBatchStoreEntry;

public interface PgBatchService {
    void add(PgBatchReadEntry entry);

    void add(PgBatchStoreEntry entry);

    void add(PgBatchEvictEntry entry);
}
