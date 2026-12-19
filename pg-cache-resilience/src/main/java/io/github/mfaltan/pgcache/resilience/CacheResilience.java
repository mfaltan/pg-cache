package io.github.mfaltan.pgcache.resilience;

import java.util.function.Supplier;

public interface CacheResilience {

    /**
     * Executes the primary operation and uses the fallback result when needed.
     *
     * @param primary operation to execute
     * @param fallback operation to use when the primary operation cannot provide a result
     * @param <T> result type
     * @return result from the primary or fallback operation
     */
    <T> T execute(Supplier<T> primary, Supplier<T> fallback);

    /**
     * Executes the primary action and runs the fallback action if it fails.
     *
     * @param primary action to execute
     * @param fallback action to run when the primary action fails
     */
    void execute(Runnable primary, Runnable fallback);
}
