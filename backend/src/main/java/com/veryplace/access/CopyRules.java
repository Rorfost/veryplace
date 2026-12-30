package com.veryplace.access;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/**
 * Everybody who can open a thing can save an own copy of it, until its owner turns this off. The rule of a collection also
 * counts for the things in it.
 *
 * <p>It stops the button and not a person: who can read a text can always copy it by hand.
 */
public interface CopyRules {

    void change(UUID ownerId, AccessKind kind, UUID itemId, boolean isAllowed);

    /** Also looks at the collections that show the thing to others. */
    boolean isAllowed(UUID ownerId, AccessKind kind, UUID itemId);

    /** The ones of these things whose own rule says no. */
    Set<UUID> findOff(UUID ownerId, Collection<UUID> itemIds);
}
