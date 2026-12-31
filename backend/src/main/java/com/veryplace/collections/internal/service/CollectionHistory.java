package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.ThingChanged;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.HistoryEntry;
import com.veryplace.collections.internal.persistence.HistoryRepository;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.common.BackgroundJob;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Who added, changed or took out something. Only the owner sees it. It knows no names and no texts, so nothing stays here
 * from a thing or a person that is gone.
 */
@Service
@RequiredArgsConstructor
public class CollectionHistory {

    public static final Duration KEPT_FOR = Duration.ofDays(90);

    private static final int PAGE_SIZE = 20;

    /** While somebody writes a note, the browser saves it every few seconds. That is one change. */
    private static final Duration ONE_CHANGE = Duration.ofHours(1);

    private final HistoryRepository history;
    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final AllThings things;
    private final AccessService access;

    /**
     * @param entry what happened
     * @param thing {@code null} when it is in the trash or gone
     * @param canPutBack true for something that was taken out, still exists and is not in the collection again
     */
    public record DescribedEntry(HistoryEntry entry, Thing thing, boolean canPutBack) {}

    /** @param nextCursor {@code null} on the last page */
    public record Page(List<DescribedEntry> entries, UUID nextCursor) {}

    /** @param cursor the last entry of the page before, or {@code null} for the first page */
    @Transactional(readOnly = true)
    public Page findPage(UUID ownerId, UUID collectionId, UUID cursor) {
        if (collections.findByIdAndAccountId(collectionId, ownerId).isEmpty()) {
            throw new CollectionNotFoundException();
        }

        List<HistoryEntry> found = history.find(collectionId, cursor, PAGE_SIZE + 1);
        List<HistoryEntry> page = found.stream().limit(PAGE_SIZE).toList();

        var existing = things.findByReference(
                ownerId, page.stream().map(CollectionHistory::referenceOf).collect(Collectors.toSet()));
        Set<ThingReference> inCollection = Set.copyOf(AllThings.referencesOf(places.findIn(collectionId)));

        return new Page(
                page.stream()
                        .map(entry -> new DescribedEntry(
                                entry,
                                existing.get(referenceOf(entry)),
                                entry.action() == HistoryEntry.Action.TAKEN_OUT
                                        && existing.containsKey(referenceOf(entry))
                                        && !inCollection.contains(referenceOf(entry))))
                        .toList(),
                found.size() > PAGE_SIZE ? page.getLast().id() : null);
    }

    /** What the owner adds alone is no news for anybody. */
    void rememberAdded(CollectionEntity collection, UUID personId, ThingReference thing) {
        boolean isOwner = personId.equals(collection.getAccountId());

        if (!isOwner || hasPeople(collection)) {
            history.addAdded(collection.getId(), isOwner ? null : personId, thing.kind(), thing.id());
        }
    }

    /** Also for the owner alone, because only this entry can bring the thing back to its place. */
    void rememberTakenOut(CollectionEntity collection, UUID personId, UUID placeId) {
        history.addTakenOut(placeId, personId.equals(collection.getAccountId()) ? null : personId);
    }

    @EventListener
    void on(ThingChanged event) {
        ThingKind.of(event.kind()).ifPresent(kind -> {
            boolean isOwner = event.personId().equals(event.ownerId());
            places.markAsNews(event.ownerId(), kind, event.thingId(), isOwner ? null : event.personId());

            // The owner knows the own changes.
            if (!isOwner) {
                history.addChanged(event.ownerId(), event.personId(), kind, event.thingId(), ONE_CHANGE);
            }
        });
    }

    /** Everybody can undo the own mistake. What somebody else took out, only the owner can put back. */
    Optional<HistoryEntry> findToPutBack(CollectionEntity collection, UUID personId, UUID placeId) {
        boolean isOwner = personId.equals(collection.getAccountId());

        return history.findTakenOut(collection.getId(), placeId)
                .filter(entry -> isOwner || personId.equals(entry.personId()));
    }

    void putBack(CollectionEntity collection, UUID personId, HistoryEntry takenOut) {
        boolean isOwner = personId.equals(collection.getAccountId());
        boolean isOwnMistake = isOwner ? takenOut.personId() == null : personId.equals(takenOut.personId());

        history.putBack(takenOut.id());

        if (isOwnMistake) {
            history.delete(takenOut.id());
        } else {
            rememberAdded(collection, personId, referenceOf(takenOut));
        }
    }

    @BackgroundJob("delete-old-collection-history")
    @Transactional
    public void deleteOld() {
        history.deleteFromBefore(Instant.now().minus(KEPT_FOR));
    }

    private boolean hasPeople(CollectionEntity collection) {
        return access.findOpenForPeople(collection.getAccountId(), AccessKind.COLLECTION)
                .contains(collection.getId());
    }

    static ThingReference referenceOf(HistoryEntry entry) {
        return new ThingReference(entry.kind(), entry.thingId());
    }
}
