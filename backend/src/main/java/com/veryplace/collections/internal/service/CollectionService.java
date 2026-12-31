package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.FollowerRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.collections.internal.persistence.SectionRepository;
import com.veryplace.collections.internal.persistence.TickRepository;
import com.veryplace.common.BrokenRule;
import com.veryplace.sharing.ShareLink;
import com.veryplace.trash.TrashTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The collections of a user. {@link PlaceService} changes what is in them. */
@Service
@RequiredArgsConstructor
public class CollectionService {

    /** The website shows all collections at once. */
    public static final int MAX_COLLECTIONS = 200;

    private static final String UNIQUE_NAME = "collections_name_unique";

    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final SectionRepository sections;
    private final TickRepository ticks;
    private final FollowerRepository followers;
    private final AllThings things;
    private final HiddenThings hiddenThings;
    private final CollectionShareService shares;
    private final ThingsForOthers thingsForOthers;
    private final AccessService access;

    /** The one that changed last comes first. */
    @Transactional(readOnly = true)
    public List<CollectionSummary> findAll(UUID accountId) {
        Map<UUID, Map<ThingKind, Long>> counts = things.findUsed(accountId, places.findAllOf(accountId)).stream()
                .collect(Collectors.groupingBy(
                        Place::collectionId, Collectors.groupingBy(Place::kind, Collectors.counting())));

        List<CollectionEntity> all = collections.findAllOf(accountId);
        Set<UUID> shared = shares.findShared(
                accountId, all.stream().map(CollectionEntity::getId).toList());
        Set<UUID> openForPeople = access.findOpenForPeople(accountId, AccessKind.COLLECTION);

        return all.stream()
                .map(collection -> new CollectionSummary(
                        collection,
                        counts.getOrDefault(collection.getId(), Map.of()),
                        shared.contains(collection.getId()) || openForPeople.contains(collection.getId())))
                .toList();
    }

    /** @param collectionId also the ID of an old folder that became a collection, because people saved such addresses */
    @Transactional(readOnly = true)
    public CollectionDetails find(UUID accountId, UUID collectionId) {
        Optional<CollectionEntity> found =
                collections.findOfAnybody(collectionId).or(() -> collections.findByOldFolder(collectionId, accountId));

        CollectionEntity collection =
                access.open(accountId, found, Right.VIEW).orElseThrow(CollectionNotFoundException::new);

        return accountId.equals(collection.getAccountId())
                ? describe(collection)
                : describeForOther(accountId, collection);
    }

    /** Nothing that is only for the owner: no private things, and no link. */
    private CollectionDetails describeForOther(UUID accountId, CollectionEntity collection) {
        UUID collectionId = collection.getId();

        return new CollectionDetails(
                collection,
                sections.findIn(collectionId),
                thingsForOthers.find(collection.getAccountId(), collectionId),
                collection.isHasSteps() ? ticks.findIn(collectionId, accountId) : Set.of(),
                null,
                Map.of(),
                0,
                followers.isFollowing(collectionId, accountId));
    }

    /** @param description {@code null} for none */
    @Transactional
    public CollectionDetails create(UUID accountId, String name, String description) {
        if (collections.countByAccountId(accountId) >= MAX_COLLECTIONS) {
            throw new TooManyCollectionsException();
        }

        CollectionEntity collection = new CollectionEntity(accountId, name, description);
        refuseTheSameNameTwice(() -> collections.saveAndFlush(collection));

        return new CollectionDetails(collection, List.of(), List.of(), Set.of(), null, Map.of(), 0, false);
    }

    @Transactional
    public CollectionDetails update(UUID accountId, UUID collectionId, CollectionChanges changes) {
        CollectionEntity collection = findAndLock(accountId, collectionId);

        if (changes.name() != null) {
            collection.rename(changes.name());
        }

        if (changes.description() != null) {
            collection.describe(changes.description().orElse(null));
        }

        if (changes.showsOwner() != null) {
            collection.showOwner(changes.showsOwner());
        }

        if (changes.hasSteps() != null) {
            collection.useSteps(changes.hasSteps());
        }

        if (changes.look() != null) {
            collection.lookLike(changes.look());
        }

        if (changes.coverPattern() != null) {
            collection.coverWith(changes.coverPattern().orElse(null), null);
        }

        refuseTheSameNameTwice(collections::flush);

        return describe(collection);
    }

    /** The things in it stay. The collection keeps its places, so a restore brings everything back. */
    @Transactional
    public void moveToTrash(UUID accountId, UUID collectionId) {
        findAndLock(accountId, collectionId).moveToTrash();
    }

    /** A collection that is not in the trash stays as it is, so the browser can safely ask two times. */
    @Transactional
    public CollectionDetails restore(UUID accountId, UUID collectionId) {
        refuseTheSameNameTwice(() -> collections.takeOutOfTrash(collectionId, accountId, TrashTime.oldestDeletion()));

        return describe(findAndLock(accountId, collectionId));
    }

    private CollectionDetails describe(CollectionEntity collection) {
        UUID ownerId = collection.getAccountId();
        List<PlacedThing> found = things.find(ownerId, places.findIn(collection.getId()));
        ShareLink share = shares.findLink(ownerId, collection.getId()).orElse(null);
        boolean hasPeople =
                access.findOpenForPeople(ownerId, AccessKind.COLLECTION).contains(collection.getId());

        return new CollectionDetails(
                collection,
                sections.findIn(collection.getId()),
                found,
                collection.isHasSteps() ? ticks.findIn(collection.getId(), ownerId) : Set.of(),
                share,
                share != null || hasPeople ? hiddenThings.find(ownerId, publicPlaces(found)) : Map.of(),
                followers.count(collection.getId()),
                false);
    }

    private static List<Place> publicPlaces(List<PlacedThing> things) {
        return things.stream()
                .map(PlacedThing::place)
                .filter(place -> !place.isPrivate())
                .toList();
    }

    private static void refuseTheSameNameTwice(Runnable change) {
        try {
            change.run();
        } catch (DataIntegrityViolationException exception) {
            throw BrokenRule.is(UNIQUE_NAME, exception) ? new CollectionNameTakenException() : exception;
        }
    }

    /** Two changes at the same moment must wait for each other. Otherwise a change could undo the deletion. */
    private CollectionEntity findAndLock(UUID accountId, UUID collectionId) {
        return collections
                .findAndLockByIdAndAccountId(collectionId, accountId)
                .orElseThrow(CollectionNotFoundException::new);
    }
}
