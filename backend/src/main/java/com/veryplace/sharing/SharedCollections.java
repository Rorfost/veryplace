package com.veryplace.sharing;

import java.util.UUID;

/**
 * The content of everything of the kind {@link SharedItemKind#COLLECTION}. The module {@code collections} has it and
 * implements this, so {@code sharing} does not need to know that module.
 */
public interface SharedCollections {

    /** False when nobody can see the collection, for example because it is in the trash. Then its link is turned off. */
    boolean exists(UUID ownerId, UUID collectionId);
}
