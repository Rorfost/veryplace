package com.veryplace.collections.internal.service;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Puts things into collections, takes them out and sorts them. The things themselves never change here. */
@Service
@RequiredArgsConstructor
public class PlaceService {

    /** The website shows everything in a collection at once. */
    public static final int MAX_THINGS = 500;

    public static final int MAX_COLLECTIONS_OF_ONE_THING = 20;

    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final AllThings things;

    /** At the end, in this order. What is there already stays at its place. */
    @Transactional
    public void add(UUID accountId, UUID collectionId, List<ThingReference> added) {
        CollectionEntity collection = findAndLock(accountId, collectionId);
        List<Place> before = places.findIn(collectionId);

        List<ThingReference> missing = added.stream()
                .distinct()
                .filter(thing -> before.stream().noneMatch(place -> isPlaceOf(place, thing)))
                .toList();

        if (missing.isEmpty()) {
            return;
        }

        if (!things.findExisting(accountId, missing).containsAll(missing)) {
            throw new ThingNotFoundException();
        }

        if (before.size() + missing.size() > MAX_THINGS) {
            throw new CollectionFullException();
        }

        for (ThingReference thing : missing) {
            if (findPlacesOf(accountId, thing.kind(), thing.id()).size() >= MAX_COLLECTIONS_OF_ONE_THING) {
                throw new TooManyPlacesException();
            }

            places.add(collectionId, thing.kind(), thing.id());
        }

        collection.markAsChanged();
    }

    /** @param afterPlaceId the place right before the new one. {@code null} moves the thing to the start */
    @Transactional
    public void move(UUID accountId, UUID collectionId, UUID placeId, UUID afterPlaceId) {
        CollectionEntity collection = findAndLock(accountId, collectionId);
        List<UUID> order = new ArrayList<>(
                places.findIn(collectionId).stream().map(Place::id).toList());

        if (!order.contains(placeId) || afterPlaceId != null && !order.contains(afterPlaceId)) {
            throw new PlaceNotFoundException();
        }

        if (placeId.equals(afterPlaceId)) {
            return;
        }

        order.remove(placeId);
        order.add(order.indexOf(afterPlaceId) + 1, placeId);

        places.sort(order);
        collection.markAsChanged();
    }

    /** The thing itself stays. */
    @Transactional
    public void remove(UUID accountId, UUID collectionId, UUID placeId) {
        CollectionEntity collection = findAndLock(accountId, collectionId);

        if (!places.delete(collectionId, placeId)) {
            throw new PlaceNotFoundException();
        }

        collection.markAsChanged();
    }

    /** In which collections a thing is. Empty for a thing of somebody else. */
    @Transactional(readOnly = true)
    public List<Place> findPlacesOf(UUID accountId, ThingKind kind, UUID thingId) {
        return places.findPlacesOf(accountId, kind, thingId);
    }

    private static boolean isPlaceOf(Place place, ThingReference thing) {
        return place.kind() == thing.kind() && place.thingId().equals(thing.id());
    }

    private CollectionEntity findAndLock(UUID accountId, UUID collectionId) {
        return collections
                .findAndLockByIdAndAccountId(collectionId, accountId)
                .orElseThrow(CollectionNotFoundException::new);
    }
}
