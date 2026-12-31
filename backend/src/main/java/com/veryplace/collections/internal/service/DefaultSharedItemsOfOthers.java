package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.SharedReference;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.search.ItemsOfOthers;
import com.veryplace.search.SearchKind;
import com.veryplace.search.SharedItemsOfOthers;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Finds everything of other people that a user can open: single things, collections, and what is in these collections. */
@Component
@RequiredArgsConstructor
class DefaultSharedItemsOfOthers implements SharedItemsOfOthers {

    /** Links and texts open with their own address, so the user finds them in the collection. */
    private static final Set<ThingKind> FOUND_IN_COLLECTIONS =
            Set.of(ThingKind.NOTE, ThingKind.TASK, ThingKind.BOOKMARK, ThingKind.FILE);

    private final AccessService access;
    private final AccountService accounts;
    private final PlaceRepository places;
    private final AllThings things;

    @Override
    @Transactional(readOnly = true)
    public ItemsOfOthers find(UUID accountId) {
        List<SharedReference> shared = access.findSharedWith(accountId);

        if (shared.isEmpty()) {
            return new ItemsOfOthers(Map.of(), Map.of());
        }

        Map<UUID, Person> owners = accounts.findPeople(
                shared.stream().map(SharedReference::ownerId).collect(Collectors.toSet()));
        Map<SearchKind, Set<UUID>> itemIds = new EnumMap<>(SearchKind.class);

        shared.stream()
                .filter(reference -> owners.containsKey(reference.ownerId()))
                .collect(Collectors.groupingBy(SharedReference::ownerId))
                .forEach((ownerId, references) -> addAll(ownerId, references, itemIds));

        return new ItemsOfOthers(
                owners.entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey, owner -> owner.getValue().name())),
                itemIds);
    }

    private void addAll(UUID ownerId, List<SharedReference> references, Map<SearchKind, Set<UUID>> itemIds) {
        Set<UUID> collectionIds = references.stream()
                .filter(reference -> reference.kind() == AccessKind.COLLECTION)
                .map(SharedReference::itemId)
                .collect(Collectors.toSet());
        Set<ThingReference> found = references.stream()
                .filter(reference -> reference.kind() != AccessKind.COLLECTION)
                .map(reference ->
                        new ThingReference(ThingKind.valueOf(reference.kind().name()), reference.itemId()))
                .collect(Collectors.toCollection(HashSet::new));
        places.findPublicIn(ownerId, collectionIds).stream()
                .filter(place -> FOUND_IN_COLLECTIONS.contains(place.kind()))
                .map(AllThings::referenceOf)
                .forEach(found::add);

        found.removeAll(things.findHidden(ownerId, List.copyOf(found)).keySet());

        add(SearchKind.COLLECTION, collectionIds, itemIds);
        found.forEach(thing -> add(SearchKind.valueOf(thing.kind().name()), Set.of(thing.id()), itemIds));
    }

    private static void add(SearchKind kind, Collection<UUID> ids, Map<SearchKind, Set<UUID>> itemIds) {
        if (!ids.isEmpty()) {
            itemIds.computeIfAbsent(kind, _ -> new HashSet<>()).addAll(ids);
        }
    }
}
