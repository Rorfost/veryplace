package com.veryplace.collections;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Answers for the modules of the things: which ones belong together? Collections in the trash do not count. */
public interface ThingsInCollections {

    /** @return empty when the collection is gone or belongs to another user. The things can be in the trash */
    Set<UUID> findThings(UUID ownerId, UUID collectionId, ThingKind kind);

    /** @return for each thing its collections, from A to Z. Things without a collection are left out */
    Map<UUID, List<CollectionName>> findCollections(UUID ownerId, ThingKind kind, Collection<UUID> thingIds);

    /** The same for all things of a kind. */
    Map<UUID, List<CollectionName>> findCollections(UUID ownerId, ThingKind kind);
}
