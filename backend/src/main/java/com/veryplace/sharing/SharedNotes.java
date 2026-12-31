package com.veryplace.sharing;

import java.util.Optional;
import java.util.UUID;

/**
 * The content of everything of the kind {@link SharedItemKind#NOTE}. The module {@code notes} has it and implements this,
 * so {@code sharing} does not need to know that module.
 */
public interface SharedNotes {

    /**
     * The note as it is now. Empty when nobody can read it, for example because it is in the trash. Then its link is
     * turned off.
     *
     * @param ownerId who made the link. A note of somebody else is never the right one
     */
    Optional<SharedNote> find(UUID ownerId, UUID noteId);
}
