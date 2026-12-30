package com.veryplace.access;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What this module needs to know about things. The module {@code collections} answers, because it reaches all kinds. */
public interface ThingDirectory {

    /**
     * The names of things that this owner has. Leaves out things in the trash. A name can be empty, such as for an empty
     * note, and then the map has an empty text.
     */
    Map<UUID, String> findNames(UUID ownerId, AccessKind kind, Collection<UUID> ids);

    /** The collections of this owner that show the thing to others. So not where it is private, and not in the trash. */
    Set<UUID> findCollectionsWith(UUID ownerId, AccessKind kind, UUID id);

    /** The collections of this owner into which this person put the thing. */
    Set<UUID> findCollectionsWhereAdded(UUID ownerId, AccessKind kind, UUID id, UUID personId);

    /** The same collections with their names, for the owner who asks why somebody can open the thing. */
    List<CollectionWithThing> describeCollectionsWith(UUID ownerId, AccessKind kind, UUID id);

    /** @param hasLink true when everybody with the link can open the collection */
    record CollectionWithThing(UUID id, String name, boolean hasLink) {}

    /** True when nobody but the owner gets the thing, such as a file that VeryPlace stopped. */
    boolean isHidden(UUID ownerId, AccessKind kind, UUID id);
}
