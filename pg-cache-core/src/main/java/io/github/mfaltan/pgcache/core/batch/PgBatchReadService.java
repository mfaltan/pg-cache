package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.core.domain.PgBatchReadEntry;

public interface PgBatchReadService {
    void add(PgBatchReadEntry entry);
}
