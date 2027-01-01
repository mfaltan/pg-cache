package io.github.mfaltan.pgcache.core.exception;

/**
 * Indicates that a cache key or value could not be serialized.
 */
public class PgCacheSerializationException extends PgCacheException {

    public PgCacheSerializationException(Exception cause) {
        super("Jackson serialization failed", cause);
    }
}
