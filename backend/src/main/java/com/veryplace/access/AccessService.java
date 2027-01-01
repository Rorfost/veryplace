package com.veryplace.access;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The one place that decides what an account may do with a thing. A person gets a right directly or through a collection, and
 * the highest one counts.
 */
public interface AccessService {

    /**
     * Lets a thing through only when the account has this right.
     *
     * <p>Ask for {@link Right#EDIT} only when the account changes the thing now, because then a {@link ThingChanged} goes
     * out.
     *
     * @param found the thing, without a look at its owner. Empty when it does not exist or is in the trash
     * @return empty when the account has no right at all. Then answer the same as for a thing that does not exist
     * @throws RightTooLowException when the account can open the thing, but the right is too low
     */
    <T extends OwnedThing> Optional<T> open(UUID accountId, Optional<T> found, Right needed);

    /** For the answer to somebody who may open the thing. */
    MyAccess describe(UUID accountId, OwnedThing thing);

    /** What other people gave to this person directly, the newest first. At most 200, so the search stays fast. */
    List<SharedReference> findSharedWith(UUID accountId);

    /** The things of this owner that have people in their list. In no order. */
    List<SharedByOwner> findSharedBy(UUID ownerId);

    /** How many different people are in the lists of these things. */
    int countPeople(UUID ownerId, Collection<UUID> itemIds);

    /**
     * Whose place in the list of a thing this is, also after the owner removed the person. Empty for an invitation by email
     * that nobody opened yet.
     */
    Optional<UUID> findAccountInList(UUID ownerId, AccessKind kind, UUID itemId, UUID personId);

    /**
     * The accounts that can open the thing now because they are in its list, without its owner. The values are their places in
     * the list.
     */
    Map<UUID, UUID> findPeopleIn(UUID ownerId, AccessKind kind, UUID itemId);

    /** Whom the owner removed. With an open link, they can still look like everybody, but not take part. */
    Set<UUID> findRemoved(UUID ownerId, AccessKind kind, UUID itemId);

    /** The things of this kind that somebody in their list can open now. A closed one is not in it. */
    Set<UUID> findOpenForPeople(UUID ownerId, AccessKind kind);

    /**
     * For somebody who opened a link with "Can edit". Check all rules of the link before. The owner sees this person in the
     * list from now on.
     *
     * @throws CannotJoinException for example when the owner removed this person
     */
    void joinWithLink(UUID accountId, AccessKind kind, UUID itemId, UUID ownerId);

    /** True when this user does not want to get anything from the person. */
    boolean isBlocked(UUID accountId, UUID personId);
}
