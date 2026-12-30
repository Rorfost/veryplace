package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.OwnedThing;
import com.veryplace.access.Right;
import com.veryplace.access.ThingDirectory;
import com.veryplace.collections.ReportedThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultReportedThings implements ReportedThings {

    private final AccessService access;
    private final ThingDirectory directory;
    private final CollectionRepository collections;
    private final AllThings things;
    private final ThingLinks links;
    private final SharingService sharing;
    private final SharedFiles files;

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findOwner(UUID accountId, SharedItemKind kind, UUID thingId) {
        // A short link, a text and a secret always have a public link.
        if (!hasPeople(kind)) {
            return Optional.empty();
        }

        Optional<Reported> found = findOwnerOfAnybody(kind, thingId)
                .filter(ownerId -> !ownerId.equals(accountId))
                .map(ownerId -> new Reported(accessKindOf(kind), thingId, ownerId));

        return access.open(accountId, found, Right.VIEW).map(Reported::getAccountId);
    }

    private Optional<UUID> findOwnerOfAnybody(SharedItemKind kind, UUID thingId) {
        return kind == SharedItemKind.COLLECTION
                ? collections.findOfAnybody(thingId).map(CollectionEntity::getAccountId)
                : things.findOwner(ThingKind.valueOf(kind.name()), thingId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findName(UUID ownerId, SharedItemKind kind, UUID thingId) {
        return Optional.ofNullable(directory
                .findNames(ownerId, accessKindOf(kind), List.of(thingId))
                .get(thingId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findLink(UUID ownerId, SharedItemKind kind, UUID thingId) {
        return links.find(ownerId, accessKindOf(kind), thingId).map(SharedItem::id);
    }

    @Override
    @Transactional
    public UUID findOrMakeLink(UUID ownerId, SharedItemKind kind, UUID thingId) {
        return findLink(ownerId, kind, thingId)
                .orElseGet(() -> kind == SharedItemKind.FILE
                        ? files.makeTurnedOffLink(ownerId, thingId)
                        : sharing.shareTurnedOff(ownerId, kind, thingId).id());
    }

    private static boolean hasPeople(SharedItemKind kind) {
        return kind == SharedItemKind.COLLECTION || kind == SharedItemKind.NOTE || kind == SharedItemKind.FILE;
    }

    /** Everything that people can open here has the same name in both lists. */
    private static AccessKind accessKindOf(SharedItemKind kind) {
        return AccessKind.valueOf(kind.name());
    }

    private record Reported(AccessKind accessKind, UUID getId, UUID getAccountId) implements OwnedThing {}
}
