package com.veryplace.sharing;

import java.time.Instant;
import java.util.UUID;

/**
 * Something new that a user shares.
 *
 * @param id keep it together with the content
 * @param code the last part of the public link. It never changes
 */
public record SharedItem(UUID id, String code, Instant createdAt) {}
