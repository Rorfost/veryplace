package com.veryplace.community.internal.persistence;

import java.time.Instant;
import java.util.UUID;

/**
 * One person follows another one.
 *
 * @param accountId who follows
 */
public record Follow(UUID id, UUID accountId, UUID followedId, Instant followedAt) {}
