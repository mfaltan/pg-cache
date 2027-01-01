package io.github.mfaltan.pgcache.core.exception;

/**
 * Base runtime exception for pg-cache operations.
 */
public class PgCacheException extends RuntimeException {

    public PgCacheException(String message, Exception cause) {
        super(message, cause);
    }

    public PgCacheException(String message) {
        super(message);
    }
}
