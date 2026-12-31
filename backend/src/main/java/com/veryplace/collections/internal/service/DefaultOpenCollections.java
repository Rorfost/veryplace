package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.collections.internal.persistence.SectionRepository;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultOpenCollections implements OpenCollections {

    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final SectionRepository sections;
    private final AllThings things;
    private final AccessService access;
    private final SharedVisits visits;
    private final SharingService sharing;

    @Override
    @Transactional(readOnly = true)
    public OpenCollection open(UUID accountId, UUID collectionId, Right needed) {
        CollectionEntity collection = access.open(accountId, collections.findOfAnybody(collectionId), needed)
                .orElseThrow(CollectionNotFoundException::new);

        return ofPerson(accountId, collection);
    }

    @Override
    @Transactional
    public OpenCollection visit(String visitKey, UUID accountId) {
        Visit visit = visits.check(visitKey);
        // It can be in the trash. For a visitor, this is the same as a link that is turned off.
        CollectionEntity collection = collections
                .findByIdAndAccountId(visit.contentId(), visit.ownerId())
                .orElseThrow(SharedItemTurnedOffException::new);
        UUID ownerId = collection.getAccountId();
        UUID collectionId = collection.getId();

        if (accountId != null && isInList(accountId, ownerId, collectionId)) {
            return ofPerson(accountId, collection);
        }

        boolean isRemoved = accountId != null
                && access.findRemoved(ownerId, AccessKind.COLLECTION, collectionId)
                        .contains(accountId);

        return new OpenCollection(collectionId, ownerId, accountId, Right.VIEW, visit.itemId(), false, isRemoved);
    }

    private boolean isInList(UUID accountId, UUID ownerId, UUID collectionId) {
        return accountId.equals(ownerId) || findPeopleIn(ownerId, collectionId).contains(accountId);
    }

    private OpenCollection ofPerson(UUID accountId, CollectionEntity collection) {
        return new OpenCollection(
                collection.getId(),
                collection.getAccountId(),
                accountId,
                access.describe(accountId, collection).right(),
                null,
                true,
                false);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findStillWelcome(UUID ownerId, UUID collectionId, Map<UUID, UUID> linkOf) {
        if (linkOf.isEmpty()) {
            return Set.of();
        }

        Set<UUID> inList = findPeopleIn(ownerId, collectionId);
        Set<UUID> removed = access.findRemoved(ownerId, AccessKind.COLLECTION, collectionId);
        Set<UUID> openLinks = sharing.findAllLinksTo(ownerId, collectionId).stream()
                .filter(link -> link.role() != LinkRole.COLLECT && isOpen(link.status()))
                .map(SharedItem::id)
                .collect(Collectors.toSet());

        return linkOf.entrySet().stream()
                .filter(person -> person.getKey().equals(ownerId)
                        || inList.contains(person.getKey())
                        || (!removed.contains(person.getKey())
                                && person.getValue() != null
                                && openLinks.contains(person.getValue())))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    /** Somebody who used one of the last opens is still inside. */
    private static boolean isOpen(SharedItemStatus status) {
        return status == SharedItemStatus.ACTIVE || status == SharedItemStatus.USED_UP;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findPeopleIn(UUID ownerId, UUID collectionId) {
        return access.findPeopleIn(ownerId, AccessKind.COLLECTION, collectionId).keySet();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VisibleThing> findThings(UUID ownerId, UUID collectionId) {
        List<Place> shared = places.findIn(collectionId).stream()
                .filter(place -> !place.isPrivate())
                .toList();

        return things.find(ownerId, shared).stream()
                .map(placed -> new VisibleThing(
                        placed.place().id(),
                        placed.place().sectionId(),
                        placed.thing().name()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasSection(UUID collectionId, UUID sectionId) {
        return sections.findIn(collectionId).stream()
                .anyMatch(section -> section.id().equals(sectionId));
    }
}
