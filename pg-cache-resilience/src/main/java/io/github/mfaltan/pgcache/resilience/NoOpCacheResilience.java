package io.github.mfaltan.pgcache.resilience;

import io.github.mfaltan.pgcache.common.Constants;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Supplier;

/**
 * Resilience implementation that runs the primary operation without circuit breaking.
 */
@Slf4j
public class NoOpCacheResilience implements CacheResilience{

    /**
     * Executes the primary supplier and returns {@code null} if it throws a runtime exception.
     *
     * @param primary operation to execute
     * @param fallback ignored by this no-op resilience implementation
     * @param <T> result type
     * @return primary result, or {@code null} if the primary operation fails
     */
    @Override
    public <T> T execute(Supplier<T> primary, Supplier<T> fallback) {
        try {
            return primary.get();
        } catch (RuntimeException e) {
            log.warn(Constants.MARKER, "Problem with pgCache, returning null", e);
            return null;
        }
    }

    /**
     * Executes the primary action and suppresses runtime exceptions.
     *
     * @param primary action to execute
     * @param fallback ignored by this no-op resilience implementation
     */
    @Override
    public void execute(Runnable primary, Runnable fallback) {
        try {
            primary.run();
        } catch (RuntimeException e) {
            log.warn(Constants.MARKER, "Problem with pgCache, returning null", e);
        }
    }
}
