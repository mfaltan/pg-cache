package io.github.mfaltan.pgcache.core.util;

import java.time.LocalDateTime;

public interface CurrentDateTimeProvider {

    /**
     * Returns the current local date and time.
     *
     * @return current local date and time
     */
    LocalDateTime now();
}