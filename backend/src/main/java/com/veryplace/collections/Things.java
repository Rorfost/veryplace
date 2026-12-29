package com.veryplace.collections;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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

    /** What a visitor of a shared collection sees of them. */
    default List<Thing> findForVisitors(UUID ownerId, Collection<UUID> thingIds) {
        return find(ownerId, thingIds);
    }

    /** The ones that visitors must not get, also when the owner shares the collection. */
    default Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> thingIds) {
        return Map.of();
    }
}
