package io.github.mfaltan.pgcache.core.exception;

/**
 * Indicates a storage or database operation failure.
 */
public class PgCacheStoreException extends PgCacheException{
    public PgCacheStoreException(String message) {
        super(message);
    }

    public PgCacheStoreException(String message, Exception cause) {
        super(message, cause);
    }
}
