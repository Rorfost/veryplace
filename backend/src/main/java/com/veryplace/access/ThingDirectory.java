package com.veryplace.access;

import java.util.Collection;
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

    /** True when nobody but the owner gets the thing, such as a file that VeryPlace stopped. */
    boolean isHidden(UUID ownerId, AccessKind kind, UUID id);
}
