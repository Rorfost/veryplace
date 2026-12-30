package com.veryplace.collections;

import com.veryplace.access.Right;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * For everything that people do together in a collection, such as a vote. It decides who may come in, so no other module
 * needs its own rules for that.
 */
public interface OpenCollections {

    /**
     * For the owner and the people in the list.
     *
     * @throws CollectionNotFoundException when this account cannot open it
     */
    OpenCollection open(UUID accountId, UUID collectionId, Right needed);

    /**
     * For somebody who opened a link to it. Checks the link again.
     *
     * @param accountId {@code null} without a login
     */
    OpenCollection visit(String visitKey, UUID accountId);

    /**
     * Who of these people can still open the collection. Somebody can lose the access at any time, and then their open vote
     * or their work does not count anymore.
     *
     * @param linkOf the link that each account used. The value is {@code null} for somebody in the list
     */
    Set<UUID> findStillWelcome(UUID ownerId, UUID collectionId, Map<UUID, UUID> linkOf);

    /** The accounts in the list that can open it now, without the owner. */
    Set<UUID> findPeopleIn(UUID ownerId, UUID collectionId);

    /** Everything in it that others can see, in the order of the collection. */
    List<VisibleThing> findThings(UUID ownerId, UUID collectionId);

    boolean hasSection(UUID collectionId, UUID sectionId);

    /**
     * @param placeId the place in this collection
     * @param sectionId empty for a thing above the first heading
     * @param name can be empty, such as for an empty note
     */
    record VisibleThing(UUID placeId, UUID sectionId, String name) {}
}
