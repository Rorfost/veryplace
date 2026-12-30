package com.veryplace.access;

import java.util.UUID;

/** A thing of somebody else that a person can open. The thing can be in the trash now. */
public record SharedReference(AccessKind kind, UUID itemId, UUID ownerId) {}
