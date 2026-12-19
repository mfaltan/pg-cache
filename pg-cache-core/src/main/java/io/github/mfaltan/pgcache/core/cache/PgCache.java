package io.github.mfaltan.pgcache.core.cache;

import org.springframework.cache.Cache;

public interface PgCache extends Cache {

    /**
     * Removes up to the specified number of expired entries from this cache.
     *
     * @param limit maximum number of expired entries to remove
     */
    void evictExpired(int limit);
}
