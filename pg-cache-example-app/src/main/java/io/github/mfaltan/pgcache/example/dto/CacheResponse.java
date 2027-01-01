package io.github.mfaltan.pgcache.example.dto;

import java.util.List;
import java.util.UUID;

/**
 * Response containing generated cache payload values.
 *
 * @param uuids generated UUID values returned for a cache request
 */
public record CacheResponse(
        List<UUID> uuids
) {

}