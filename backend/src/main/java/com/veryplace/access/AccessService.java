package com.veryplace.access;

import java.util.List;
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

    /** The things of this kind that somebody in their list can open now. A closed one is not in it. */
    Set<UUID> findOpenForPeople(UUID ownerId, AccessKind kind);

    /**
     * For somebody who opened a link with "Can edit". Check all rules of the link before. The owner sees this person in the
     * list from now on.
     *
     * @throws CannotJoinException for example when the owner removed this person
     */
    void joinWithLink(UUID accountId, AccessKind kind, UUID itemId, UUID ownerId);
}
