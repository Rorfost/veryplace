package com.veryplace.collections;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The things of one kind. The module that has them implements it, so a collection does not need to know that module.
 *
 * <p>It never finds a thing in the trash, or a thing of somebody else.
 */
public interface Things {

    ThingKind kind();

    /** Leaves out what it does not find. The order does not matter. */
    List<Thing> find(UUID ownerId, Collection<UUID> thingIds);

    /** The same, but only the IDs. So it is fast for the things of many collections. */
    Set<UUID> findExisting(UUID ownerId, Collection<UUID> thingIds);

    /** Whose thing it is. Check the access of the person who asks. Empty for a kind that is always its own link. */
    default Optional<UUID> findOwner(UUID thingId) {
        return Optional.empty();
    }

    /** What a visitor of a shared collection sees of them. */
    default List<Thing> findForVisitors(UUID ownerId, Collection<UUID> thingIds) {
        return find(ownerId, thingIds);
    }

    /** The ones that visitors must not get, also when the owner shares the collection. */
    default Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> thingIds) {
        return Map.of();
    }

    /**
     * Makes a copy for somebody else. Only for the kinds that a user can put into a collection of another user.
     *
     * @param accountId whose thing it is
     * @param ownerId who gets the copy
     * @param afterCopy gets the ID of the copy, in the same transaction. When it fails, there is no copy
     */
    default void copy(UUID accountId, UUID thingId, UUID ownerId, Consumer<UUID> afterCopy) {
        throw new UnsupportedOperationException("No copies of " + kind());
    }

    /** For the kinds that another person can add. Leaves out what it does not find. */
    default void moveToTrash(UUID ownerId, Collection<UUID> thingIds) {
        throw new UnsupportedOperationException("Nobody else adds " + kind());
    }
}
