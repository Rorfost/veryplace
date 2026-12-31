package com.veryplace.collections.internal.service;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.NewThing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.WaitingFiles;
import com.veryplace.collections.internal.persistence.CollectingRepository;
import com.veryplace.collections.internal.persistence.CollectingRules;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.WaitingThing;
import com.veryplace.common.FrontendProperties;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.SharedItemLockedException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Other people add things to a collection with a link that only collects. Everything waits until the owner keeps it, so
 * nobody can put something bad into a collection that others see.
 */
@Service
@RequiredArgsConstructor
public class CollectingService {

    private final CollectionRepository collections;
    private final CollectingRepository collecting;
    private final PlaceService places;
    private final AllThings things;
    private final WaitingFiles files;
    private final SharingService sharing;
    private final FrontendProperties frontend;

    @Transactional(readOnly = true)
    public Collecting find(UUID ownerId, UUID collectionId) {
        checkOwner(ownerId, collectionId);

        return describe(ownerId, collectionId);
    }

    /**
     * Starts it, or changes its rules. A link that was off is on again.
     *
     * @param expiresAt {@code null} for no end
     */
    @Transactional
    public Collecting start(UUID ownerId, UUID collectionId, CollectingRules rules, Instant expiresAt) {
        findAndLock(ownerId, collectionId);

        List<SharedItem> links = sharing.findAllLinksTo(ownerId, collectionId);

        // VeryPlace stopped the collection, so it must not come back with another link.
        if (links.stream().anyMatch(link -> link.status() == SharedItemStatus.BLOCKED)) {
            throw new SharedItemLockedException();
        }

        collecting.saveRules(collectionId, rules);
        findLink(links)
                .ifPresentOrElse(
                        link -> sharing.change(
                                ownerId,
                                link.id(),
                                new RuleChanges(null, Optional.ofNullable(expiresAt), null, null, false)),
                        () -> sharing.shareAgain(
                                ownerId,
                                SharedItemKind.COLLECTION,
                                collectionId,
                                LinkRole.COLLECT,
                                null,
                                null,
                                new AccessRules(expiresAt, null, null)));

        return describe(ownerId, collectionId);
    }

    /** What waits already stays. */
    @Transactional
    public void stop(UUID ownerId, UUID collectionId) {
        checkOwner(ownerId, collectionId);

        findLink(sharing.findAllLinksTo(ownerId, collectionId))
                .ifPresent(link -> sharing.change(ownerId, link.id(), RuleChanges.turnOff(true)));
    }

    /** The oldest is first. */
    @Transactional(readOnly = true)
    public WaitingThings findWaiting(UUID ownerId, UUID collectionId) {
        checkOwner(ownerId, collectionId);

        return withFiles(collecting.findWaiting(collectionId));
    }

    /** 0 for everybody else, because only the owner may know about them. */
    @Transactional(readOnly = true)
    public int countWaiting(UUID accountId, CollectionEntity collection) {
        return collection.getAccountId().equals(accountId) ? collecting.countWaiting(collection.getId()) : 0;
    }

    /**
     * The things go into the collection, and belong to the owner like all others. All of them or none.
     *
     * @throws WaitingThingNotFoundException when one of them does not wait any more
     */
    @Transactional
    public void keep(UUID ownerId, UUID collectionId, Set<UUID> ids) {
        CollectionEntity collection = findAndLock(ownerId, collectionId);

        for (WaitingThing thing : findChosen(collectionId, ids)) {
            ThingReference kept = make(ownerId, thing);
            places.addKept(collection, kept, thing.personId(), thing.personName());
            collecting.markAsKept(thing.id());
        }
    }

    /** Nobody can bring them back. */
    @Transactional
    public void delete(UUID ownerId, UUID collectionId, Set<UUID> ids) {
        findAndLock(ownerId, collectionId);

        List<WaitingThing> chosen = findChosen(collectionId, ids);
        files.refuse(ownerId, filesOf(chosen));
        collecting.delete(collectionId, ids);
    }

    private ThingReference make(UUID ownerId, WaitingThing thing) {
        return switch (thing.kind()) {
            case NOTE -> things.make(ownerId, NewThing.note(thing.title(), thing.text(), NewThing.Format.PLAIN));
            case BOOKMARK -> things.make(ownerId, NewThing.bookmark(thing.url(), thing.title()));
            case FILE -> keepFile(ownerId, thing.fileId());
            default -> throw new IllegalStateException("Nobody can send a " + thing.kind());
        };
    }

    private ThingReference keepFile(UUID ownerId, UUID fileId) {
        if (!files.keep(ownerId, fileId)) {
            throw new WaitingThingNotFoundException();
        }

        return new ThingReference(ThingKind.FILE, fileId);
    }

    private List<WaitingThing> findChosen(UUID collectionId, Set<UUID> ids) {
        List<WaitingThing> chosen = collecting.findWaiting(collectionId).stream()
                .filter(thing -> ids.contains(thing.id()))
                .toList();

        if (chosen.size() < ids.size()) {
            throw new WaitingThingNotFoundException();
        }

        return chosen;
    }

    /** A file whose upload is not complete is missing in the names, but the thing is there only after it. */
    WaitingThings withFiles(List<WaitingThing> found) {
        return new WaitingThings(found, files.find(filesOf(found)));
    }

    static List<UUID> filesOf(List<WaitingThing> things) {
        return things.stream()
                .map(WaitingThing::fileId)
                .filter(Objects::nonNull)
                .toList();
    }

    private Collecting describe(UUID ownerId, UUID collectionId) {
        ShareLink link = findLink(sharing.findAllLinksTo(ownerId, collectionId))
                .map(item -> new ShareLink(item, frontend.addressOf(item.path())))
                .orElse(null);

        return new Collecting(collecting.findRules(collectionId), link, collecting.countWaiting(collectionId));
    }

    private static Optional<SharedItem> findLink(List<SharedItem> links) {
        return links.stream().filter(link -> link.role() == LinkRole.COLLECT).findFirst();
    }

    private void checkOwner(UUID ownerId, UUID collectionId) {
        collections.findByIdAndAccountId(collectionId, ownerId).orElseThrow(CollectionNotFoundException::new);
    }

    private CollectionEntity findAndLock(UUID ownerId, UUID collectionId) {
        return collections
                .findAndLockByIdAndAccountId(collectionId, ownerId)
                .orElseThrow(CollectionNotFoundException::new);
    }
}
