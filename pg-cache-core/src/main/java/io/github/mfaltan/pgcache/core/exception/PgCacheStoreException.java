package io.github.mfaltan.pgcache.core.exception;

public class PgCacheStoreException extends PgCacheException{
    public PgCacheStoreException(String message) {
        super(message);
    }

    public PgCacheStoreException(String message, Exception cause) {
        super(message, cause);
    }
}
