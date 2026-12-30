package com.veryplace.sharing;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Short links and shared texts for other modules, such as collections. All other kinds have a module of their own. */
public interface SharedContents {

    /** Leaves out what does not belong to the user. The order does not matter. */
    List<SharedContent> find(UUID ownerId, SharedItemKind kind, Collection<UUID> itemIds);

    /** Everything in them. Check before that the person who asks may read it. */
    List<WholeContent> findWhole(UUID ownerId, SharedItemKind kind, Collection<UUID> itemIds);

    /** The same as {@link #find}, but only the IDs. */
    Set<UUID> findExisting(UUID ownerId, SharedItemKind kind, Collection<UUID> itemIds);
}
