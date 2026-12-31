package com.veryplace.access;

import java.util.UUID;

/**
 * Somebody changes a thing right now, in the same transaction.
 *
 * @param personId who changes it. It can be the owner
 */
public record ThingChanged(UUID personId, UUID ownerId, AccessKind kind, UUID thingId) {}
