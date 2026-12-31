package com.veryplace.access;

import java.time.Instant;
import java.util.UUID;

/**
 * A thing that its owner gave to people, or closed for them. The thing can be in the trash now.
 *
 * @param people how many are in the list
 * @param sharedAt when the last one came
 */
public record SharedByOwner(AccessKind kind, UUID itemId, int people, Instant sharedAt) {}
