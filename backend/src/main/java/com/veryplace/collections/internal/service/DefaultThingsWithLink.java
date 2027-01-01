package com.veryplace.collections.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.ThingsWithLink;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class DefaultThingsWithLink implements ThingsWithLink {

    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final AllThings things;
    private final ThingLinks links;
    private final SharingService sharing;

    @Override
    public Optional<SharedItem> findLink(UUID ownerId, SharedItemKind kind, UUID thingId) {
        // A secret opens only once, so it is not a thing for a page.
        if (kind == SharedItemKind.SECRET || !exists(ownerId, kind, thingId)) {
            return Optional.empty();
        }

        return switch (kind) {
            // These things are their links.
            case LINK, TEXT ->
                sharing.findAll(ownerId, List.of(thingId)).stream().findFirst();
            default -> links.find(ownerId, thingId);
        };
    }

    private boolean exists(UUID ownerId, SharedItemKind kind, UUID thingId) {
        return kind == SharedItemKind.COLLECTION
                ? collections.findByIdAndAccountId(thingId, ownerId).isPresent()
                : !things.find(ownerId, thingKindOf(kind), List.of(thingId)).isEmpty();
    }

    @Override
    public List<ThingWithLink> describe(UUID ownerId, SharedItemKind kind, Collection<UUID> thingIds) {
        if (kind == SharedItemKind.COLLECTION) {
            return describeCollections(ownerId, thingIds);
        }

        return things.find(ownerId, thingKindOf(kind), thingIds).stream()
                .map(thing -> new ThingWithLink(thing.id(), thing.name(), thing.text(), null, null, null))
                .toList();
    }

    private List<ThingWithLink> describeCollections(UUID ownerId, Collection<UUID> collectionIds) {
        Map<UUID, Long> numbers = countForVisitors(ownerId, collectionIds);

        return collections.findAllByIds(ownerId, collectionIds).stream()
                .map(collection -> new ThingWithLink(
                        collection.getId(),
                        collection.getName(),
                        collection.getDescription(),
                        numbers.getOrDefault(collection.getId(), 0L).intValue(),
                        collection.getCoverPattern(),
                        collection.getCoverPictureId()))
                .toList();
    }

    /** One question to each module for all collections together. */
    private Map<UUID, Long> countForVisitors(UUID ownerId, Collection<UUID> collectionIds) {
        List<Place> used = things.findUsed(ownerId, places.findPublicIn(ownerId, collectionIds));
        Map<ThingReference, HiddenReason> hidden = things.findHidden(ownerId, AllThings.referencesOf(used));

        return used.stream()
                .filter(place -> !hidden.containsKey(AllThings.referenceOf(place)))
                .collect(Collectors.groupingBy(Place::collectionId, Collectors.counting()));
    }

    private static ThingKind thingKindOf(SharedItemKind kind) {
        return ThingKind.valueOf(kind.name());
    }
}
