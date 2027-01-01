package io.github.mfaltan.pgcache.core.exception;

/**
 * Indicates that a cached value could not be deserialized.
 */
public class PgCacheDeserializationException extends PgCacheException {

    public PgCacheDeserializationException(Exception cause) {
        super("Jackson deserialization failed", cause);
    }
}
