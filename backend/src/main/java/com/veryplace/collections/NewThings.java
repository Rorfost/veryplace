package com.veryplace.collections;

import java.util.UUID;

/**
 * Lets a module make a thing directly in a collection, also in one of somebody else.
 *
 * <p>In all methods, {@code null} for the collection means that the user makes the thing only for the own account.
 */
public interface NewThings {

    /**
     * A new thing always belongs to the owner of its collection. So it stays when the person who made it leaves.
     *
     * @throws CollectionNotFoundException when this account cannot open the collection
     * @throws CollectionFullException when nothing more fits into it
     * @throws com.veryplace.access.RightTooLowException when this account can only view it
     */
    UUID findOwner(UUID accountId, UUID collectionId);

    /**
     * Call it in the same transaction in which the thing is saved. It checks everything once more.
     *
     * @param accountId who made the thing
     */
    void add(UUID accountId, UUID collectionId, ThingKind kind, UUID thingId);
}
