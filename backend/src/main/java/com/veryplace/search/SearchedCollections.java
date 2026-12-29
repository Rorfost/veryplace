package com.veryplace.search;

import java.util.Set;
import java.util.UUID;

/** For the search inside one collection. The module {@code collections} answers, so the search does not need to know it. */
public interface SearchedCollections {

    /** @return the IDs of everything in it. Empty when the collection is gone or belongs to another user */
    Set<UUID> findThings(UUID ownerId, UUID collectionId);
}
