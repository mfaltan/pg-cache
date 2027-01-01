package io.github.mfaltan.pgcache.core.domain;

import jakarta.annotation.Nonnull;
import lombok.Builder;

import java.util.Arrays;

/**
 * Serialized cache entry containing the normalized key and value.
 *
 * @param normalizedKey serialized key used to verify hash-key matches
 * @param value serialized cached value
 */
@Builder
public record CacheEntry (

    byte[] normalizedKey,  // original key (serialized if needed)
    byte[] value // serialized value
) {

    /** {@inheritDoc} */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CacheEntry(byte[] key, byte[] value1))) return false;
        return Arrays.equals(normalizedKey, key)
                && Arrays.equals(value, value1);
    }

    /** {@inheritDoc} */
    @Override
    public int hashCode() {
        int result = Arrays.hashCode(normalizedKey);
        result = 31 * result + Arrays.hashCode(value);
        return result;
    }

    /** {@inheritDoc} */
    @Override
    @Nonnull
    public String toString() {
        return "CacheEntry{" +
                "normalizedKey=" + Arrays.toString(normalizedKey) +
                ", value=" + Arrays.toString(value) +
                '}';
    }
}
