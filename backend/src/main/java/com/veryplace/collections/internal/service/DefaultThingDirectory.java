package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.ThingDirectory.CollectionWithThing;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tells the module {@code access} about collections and the things in them. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class DefaultThingDirectory implements ThingDirectory {

    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final AllThings things;
    private final SharingService sharing;

    @Override
    public Map<UUID, String> findNames(UUID ownerId, AccessKind kind, Collection<UUID> ids) {
        if (kind == AccessKind.COLLECTION) {
            return collections.findAllByIds(ownerId, ids).stream()
                    .collect(Collectors.toMap(CollectionEntity::getId, CollectionEntity::getName));
        }

        return things.find(ownerId, thingKindOf(kind), ids).stream()
                .collect(Collectors.toMap(Thing::id, thing -> Objects.requireNonNullElse(thing.name(), "")));
    }

    @Override
    public Set<UUID> findCollectionsWith(UUID ownerId, AccessKind kind, UUID id) {
        Set<UUID> collectionIds = places.findPlacesOf(ownerId, thingKindOf(kind), id).stream()
                .filter(place -> !place.isPrivate())
                .map(Place::collectionId)
                .collect(Collectors.toSet());

        collectionIds.removeAll(findStopped(ownerId, collectionIds));

        return collectionIds;
    }

    @Override
    public Set<UUID> findCollectionsWhereAdded(UUID ownerId, AccessKind kind, UUID id, UUID personId) {
        return places.findPlacesOf(ownerId, thingKindOf(kind), id).stream()
                .filter(place -> personId.equals(place.addedBy()))
                .map(Place::collectionId)
                .collect(Collectors.toSet());
    }

    /** VeryPlace stopped the link of the collection, so nobody else gets anything through it. */
    private Set<UUID> findStopped(UUID ownerId, Set<UUID> collectionIds) {
        if (collectionIds.isEmpty()) {
            return Set.of();
        }

        return sharing.findLinksTo(ownerId, collectionIds).entrySet().stream()
                .filter(link -> link.getValue().status() == SharedItemStatus.BLOCKED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    public List<CollectionWithThing> describeCollectionsWith(UUID ownerId, AccessKind kind, UUID id) {
        Set<UUID> collectionIds = findCollectionsWith(ownerId, kind, id);
        Set<UUID> open = sharing.findOpenAmong(ownerId, collectionIds);

        return collections.findAllByIds(ownerId, collectionIds).stream()
                .map(collection -> new CollectionWithThing(
                        collection.getId(), collection.getName(), open.contains(collection.getId())))
                .toList();
    }

    @Override
    public boolean isHidden(UUID ownerId, AccessKind kind, UUID id) {
        if (kind == AccessKind.COLLECTION) {
            return !findStopped(ownerId, Set.of(id)).isEmpty();
        }

        return !things.findHidden(ownerId, List.of(new ThingReference(thingKindOf(kind), id)))
                .isEmpty();
    }

    /** All kinds except the collection itself have the same names. */
    private static ThingKind thingKindOf(AccessKind kind) {
        return ThingKind.valueOf(kind.name());
    }
}
