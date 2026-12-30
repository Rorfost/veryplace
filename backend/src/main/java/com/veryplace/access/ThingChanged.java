package com.veryplace.access;

import java.util.UUID;

/**
 * Somebody who is not the owner changes a thing right now, in the same transaction.
 *
 * @param personId who changes it
 */
public record ThingChanged(UUID personId, UUID ownerId, AccessKind kind, UUID thingId) {}
