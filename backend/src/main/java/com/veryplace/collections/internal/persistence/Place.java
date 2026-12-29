package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.ThingKind;
import java.util.UUID;

/** One place in a collection. The thing can be in the trash. */
public record Place(UUID id, UUID collectionId, ThingKind kind, UUID thingId) {}
