package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.HistoryEntry;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.collections.internal.persistence.SectionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
    private final SectionRepository sections;
    private final AllThings things;
    private final AccessService access;
    private final CollectionHistory history;

    /** Own things of the owner. At the end of the things without a section, in this order. What is there already stays at its place. */
    @Transactional
    public void add(UUID accountId, UUID collectionId, List<ThingReference> added) {
        CollectionEntity collection = findAndLock(accountId, collectionId, Right.OWNER);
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

            places.add(collectionId, thing.kind(), thing.id(), null, null);
            history.rememberAdded(collection, accountId, thing);
        }

        collection.markAsChanged();
    }

    /**
     * A thing that was made for this collection a moment ago, in the same transaction.
     *
     * @param accountId who made it. The thing itself belongs to the owner of the collection
     */
    @Transactional
    public void addNew(UUID accountId, UUID collectionId, ThingReference thing) {
        CollectionEntity collection = findAndLock(accountId, collectionId, Right.ADD);

        List<Place> before = places.findIn(collectionId);

        // Such as a website that the owner saved in this collection before.
        if (before.stream().anyMatch(place -> isPlaceOf(place, thing))) {
            return;
        }

        if (before.size() >= MAX_THINGS) {
            throw new CollectionFullException();
        }

        boolean isOwner = accountId.equals(collection.getAccountId());

        places.add(collectionId, thing.kind(), thing.id(), isOwner ? null : accountId, null);
        history.rememberAdded(collection, accountId, thing);
        collection.markAsChanged();
    }

    /**
     * Something that waited for the owner, a moment after it became a thing of the owner. Call it in a transaction, with a
     * locked collection.
     *
     * @param personId who sent it. {@code null} for somebody without an account
     * @param personName only for somebody without an account
     */
    void addKept(CollectionEntity collection, ThingReference thing, UUID personId, String personName) {
        List<Place> before = places.findIn(collection.getId());

        if (before.stream().anyMatch(place -> isPlaceOf(place, thing))) {
            return;
        }

        if (before.size() >= MAX_THINGS) {
            throw new CollectionFullException();
        }

        boolean isFromOwner = collection.getAccountId().equals(personId);
        places.add(collection.getId(), thing.kind(), thing.id(), isFromOwner ? null : personId, personName);
        history.rememberAdded(collection, personId == null ? collection.getAccountId() : personId, thing);
    }

    /** For a click by mistake. The thing gets the same place as before. */
    @Transactional
    public void putBack(UUID accountId, UUID collectionId, UUID placeId) {
        CollectionEntity collection = findAndLock(accountId, collectionId, Right.ADD);
        List<Place> before = places.findIn(collectionId);

        // The browser can safely ask two times.
        if (before.stream().anyMatch(place -> place.id().equals(placeId))) {
            return;
        }

        HistoryEntry takenOut =
                history.findToPutBack(collection, accountId, placeId).orElseThrow(PlaceNotFoundException::new);
        List<ThingReference> thing = List.of(CollectionHistory.referenceOf(takenOut));

        if (things.findExisting(collection.getAccountId(), thing).isEmpty()) {
            throw new ThingNotFoundException();
        }

        if (before.size() >= MAX_THINGS) {
            throw new CollectionFullException();
        }

        history.putBack(collection, accountId, takenOut);
        collection.markAsChanged();
    }

    /**
     * They go to the trash. A thing in the trash keeps its place, so the owner can bring it back.
     *
     * @param personId the place in the list of people, also after the owner removed this person
     */
    @Transactional
    public void deleteAddedBy(UUID ownerId, UUID collectionId, UUID personId) {
        findAndLock(ownerId, collectionId, Right.OWNER);

        UUID addedBy = access.findAccountInList(ownerId, AccessKind.COLLECTION, collectionId, personId)
                .orElse(null);

        List<Place> theirs = places.findIn(collectionId).stream()
                .filter(place -> addedBy != null && addedBy.equals(place.addedBy()))
                .toList();

        things.moveToTrash(ownerId, AllThings.referencesOf(theirs));
    }

    @Transactional
    public void change(UUID accountId, UUID collectionId, UUID placeId, PlaceChanges changes) {
        CollectionEntity collection =
                findAndLock(accountId, collectionId, changes.isPrivate() == null ? Right.EDIT : Right.OWNER);
        List<Place> all = places.findIn(collectionId);
        Place changed = findPlace(all, placeId);
        checkVisible(accountId, collection, changed);

        if (changes.isPrivate() != null) {
            places.changePrivacy(placeId, changes.isPrivate());
        }

        if (changes.afterPlaceId() != null || changes.sectionId() != null) {
            move(collectionId, all, changed, changes);
        }

        collection.markAsChanged();
    }

    /** The order inside of each section counts, so the place needs to be right only between the ones of its section. */
    private void move(UUID collectionId, List<Place> all, Place moved, PlaceChanges changes) {
        UUID afterPlaceId =
                changes.afterPlaceId() == null ? null : changes.afterPlaceId().orElse(null);

        if (moved.id().equals(afterPlaceId)) {
            return;
        }

        UUID sectionId = findNewSection(collectionId, all, moved, changes);
        List<Place> order = new ArrayList<>(all);
        order.remove(moved);

        if (afterPlaceId != null) {
            order.add(order.indexOf(findPlace(all, afterPlaceId)) + 1, moved);
        } else if (changes.afterPlaceId() != null) {
            order.addFirst(moved);
        } else {
            order.addLast(moved);
        }

        places.moveToSection(List.of(moved.id()), sectionId);
        places.sort(order.stream().map(Place::id).toList());
    }

    /** @return {@code null} for the things above the first heading */
    private UUID findNewSection(UUID collectionId, List<Place> all, Place moved, PlaceChanges changes) {
        if (changes.afterPlaceId() != null && changes.afterPlaceId().isPresent()) {
            return findPlace(all, changes.afterPlaceId().get()).sectionId();
        }

        if (changes.sectionId() == null) {
            return moved.sectionId();
        }

        UUID sectionId = changes.sectionId().orElse(null);

        if (sectionId != null
                && sections.findIn(collectionId).stream()
                        .noneMatch(section -> section.id().equals(sectionId))) {
            throw new SectionNotFoundException();
        }

        return sectionId;
    }

    private static Place findPlace(List<Place> places, UUID placeId) {
        return places.stream()
                .filter(place -> place.id().equals(placeId))
                .findFirst()
                .orElseThrow(PlaceNotFoundException::new);
    }

    /** The thing itself stays. Who may only add things can take out only the own ones. */
    @Transactional
    public void remove(UUID accountId, UUID collectionId, UUID placeId) {
        CollectionEntity collection = findAndLock(accountId, collectionId, Right.ADD);
        Place place = findPlace(places.findIn(collectionId), placeId);
        checkVisible(accountId, collection, place);

        if (!accountId.equals(place.addedBy())) {
            access.open(accountId, Optional.of(collection), Right.EDIT);
        }

        history.rememberTakenOut(collection, accountId, placeId);
        places.delete(collectionId, placeId);
        collection.markAsChanged();
    }

    /** For everybody but the owner, a private thing looks like it is not there. */
    private static void checkVisible(UUID accountId, CollectionEntity collection, Place place) {
        if (place.isPrivate() && !accountId.equals(collection.getAccountId())) {
            throw new PlaceNotFoundException();
        }
    }

    /** In which collections a thing is. Empty for a thing of somebody else. */
    @Transactional(readOnly = true)
    public List<Place> findPlacesOf(UUID accountId, ThingKind kind, UUID thingId) {
        return places.findPlacesOf(accountId, kind, thingId);
    }

    private static boolean isPlaceOf(Place place, ThingReference thing) {
        return place.kind() == thing.kind() && place.thingId().equals(thing.id());
    }

    private CollectionEntity findAndLock(UUID accountId, UUID collectionId, Right needed) {
        return access.open(accountId, collections.findAndLockOfAnybody(collectionId), needed)
                .orElseThrow(CollectionNotFoundException::new);
    }
}
