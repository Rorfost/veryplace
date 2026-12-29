package com.veryplace.collections;

import java.util.UUID;

/** Decides about one thing of a shared collection. Ask it for every note and every file, and not only for the whole list. */
public interface VisibleThings {

    /**
     * True when the thing is in this collection now and visitors get it. The module {@code sharing} checks the link of the
     * collection.
     */
    boolean canVisitorsSee(UUID collectionId, ThingKind kind, UUID thingId);
}
