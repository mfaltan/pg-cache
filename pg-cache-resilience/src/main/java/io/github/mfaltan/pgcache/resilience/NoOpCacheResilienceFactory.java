package io.github.mfaltan.pgcache.resilience;

/**
 * Creates no-op resilience strategies.
 */
public class NoOpCacheResilienceFactory implements CacheResilienceFactory {

    /** {@inheritDoc} */
    @Override
    public CacheResilience create(String cacheName) {
        return new NoOpCacheResilience();
    }
}
