package io.github.mfaltan.pgcache.common;

public interface StoreProperties {

    /**
     * Returns the configured time-to-live in seconds, or {@code null} when unspecified.
     *
     * @return configured time-to-live, or {@code null}
     */
    Integer getTtlSeconds();
}
