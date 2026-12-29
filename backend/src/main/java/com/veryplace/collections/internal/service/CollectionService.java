package com.veryplace.collections.internal.service;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.common.BrokenRule;
import com.veryplace.trash.TrashTime;
import java.util.List;
import java.util.Map;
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
    private final AllThings things;

    /** The one that changed last comes first. */
    @Transactional(readOnly = true)
    public List<CollectionSummary> findAll(UUID accountId) {
        Map<UUID, Map<ThingKind, Long>> counts = things.findUsed(accountId, places.findAllOf(accountId)).stream()
                .collect(Collectors.groupingBy(
                        Place::collectionId, Collectors.groupingBy(Place::kind, Collectors.counting())));

        return collections.findAllOf(accountId).stream()
                .map(collection -> new CollectionSummary(collection, counts.getOrDefault(collection.getId(), Map.of())))
                .toList();
    }

    /** @param collectionId also the ID of an old folder that became a collection, because people saved such addresses */
    @Transactional(readOnly = true)
    public CollectionDetails find(UUID accountId, UUID collectionId) {
        CollectionEntity collection = collections
                .findByIdAndAccountId(collectionId, accountId)
                .or(() -> collections.findByOldFolder(collectionId, accountId))
                .orElseThrow(CollectionNotFoundException::new);

        return describe(collection);
    }

    /** @param description {@code null} for none */
    @Transactional
    public CollectionDetails create(UUID accountId, String name, String description) {
        if (collections.countByAccountId(accountId) >= MAX_COLLECTIONS) {
            throw new TooManyCollectionsException();
        }

        CollectionEntity collection = new CollectionEntity(accountId, name, description);
        refuseTheSameNameTwice(() -> collections.saveAndFlush(collection));

        return new CollectionDetails(collection, List.of());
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

        return find(accountId, collectionId);
    }

    private CollectionDetails describe(CollectionEntity collection) {
        List<Place> all = places.findIn(collection.getId());

        return new CollectionDetails(collection, things.find(collection.getAccountId(), all));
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
