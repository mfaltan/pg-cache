package io.github.mfaltan.pgcache.core.batch;

import io.github.mfaltan.pgcache.core.domain.PgBatchEvictEntry;

public interface PgBatchEvictService {
    void add(PgBatchEvictEntry entry);
}
