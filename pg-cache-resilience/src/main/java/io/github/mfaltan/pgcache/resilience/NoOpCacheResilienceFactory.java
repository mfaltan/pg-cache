package io.github.mfaltan.pgcache.resilience;

public class NoOpCacheResilienceFactory implements CacheResilienceFactory {

    /** {@inheritDoc} */
    @Override
    public CacheResilience create(String cacheName) {
        return new NoOpCacheResilience();
    }
}
