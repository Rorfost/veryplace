package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.CopyRules;
import com.veryplace.access.OwnedThing;
import com.veryplace.access.Right;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.CollectionSaved;
import com.veryplace.collections.CoverCopies;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.VisibleThings;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.SectionRepository;
import com.veryplace.collections.internal.service.FullCollections.Part;
import com.veryplace.collections.internal.service.SavedCopy.LeftOut;
import com.veryplace.collections.internal.service.SavedCopy.Reason;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.Visit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * "Save to my VeryPlace": a private copy of something that somebody else shares. It has only what the person can see, and no
 * connection to the original.
 *
 * <p>Do not call it inside a transaction, because it can ask Google about websites.
 */
@Service
@RequiredArgsConstructor
public class SaveCopyService {

    private final SharedVisits visits;
    private final AccessService access;
    private final CopyRules copyRules;
    private final CollectionRepository collections;
    private final SectionRepository sections;
    private final AllThings things;
    private final ThingsForOthers thingsForOthers;
    private final VisibleThings visibleThings;
    private final FullCollections fullCollections;
    private final CoverCopies coverCopies;
    private final TransactionOperations transactions;
    private final ApplicationEventPublisher events;

    /**
     * For somebody who opened a link.
     *
     * @param inside one thing of the shared collection. {@code null} for everything that the link opened
     */
    public SavedCopy saveWithVisit(UUID accountId, String visitKey, ThingReference inside) {
        Visit visit = visits.check(visitKey);

        if (inside != null) {
            if (visit.kind() != SharedItemKind.COLLECTION
                    || !visibleThings.canVisitorsSee(visit.contentId(), inside.kind(), inside.id())) {
                throw new ThingNotFoundException();
            }

            return save(accountId, new OwnedReference(accessKindOf(inside), inside.id(), visit.ownerId()));
        }

        return save(
                accountId,
                new OwnedReference(AccessKind.valueOf(visit.kind().name()), visit.contentId(), visit.ownerId()));
    }

    /** For somebody in the list of people, also of a collection with this thing. */
    public SavedCopy saveShared(UUID accountId, AccessKind kind, UUID thingId) {
        Optional<OwnedThing> found =
                findOwnerOfAnybody(kind, thingId).map(ownerId -> new OwnedReference(kind, thingId, ownerId));

        return save(accountId, access.open(accountId, found, Right.VIEW).orElseThrow(ThingNotFoundException::new));
    }

    private Optional<UUID> findOwnerOfAnybody(AccessKind kind, UUID thingId) {
        return kind == AccessKind.COLLECTION
                ? collections.findOfAnybody(thingId).map(CollectionEntity::getAccountId)
                : things.findOwner(ThingKind.valueOf(kind.name()), thingId);
    }

    private SavedCopy save(UUID accountId, OwnedThing original) {
        UUID ownerId = original.getAccountId();

        if (!accountId.equals(ownerId) && !copyRules.isAllowed(ownerId, original.accessKind(), original.getId())) {
            throw new CopiesOffException();
        }

        return original.accessKind() == AccessKind.COLLECTION
                ? saveCollection(accountId, ownerId, original.getId())
                : saveThing(
                        accountId,
                        ownerId,
                        new ThingReference(
                                ThingKind.valueOf(original.accessKind().name()), original.getId()));
    }

    private SavedCopy saveThing(UUID accountId, UUID ownerId, ThingReference original) {
        List<ThingReference> one = List.of(original);

        if (things.findExisting(ownerId, one).isEmpty()
                || !things.findHidden(ownerId, one).isEmpty()) {
            throw new ThingNotFoundException();
        }

        ThingReference copy =
                transactions.execute(_ -> things.save(ownerId, one, accountId)).get(original);

        if (copy == null) {
            throw original.kind() == ThingKind.FILE ? new NoSpaceForCopyException() : new ThingNotFoundException();
        }

        return new SavedCopy(accessKindOf(copy), copy.id(), List.of());
    }

    private SavedCopy saveCollection(UUID accountId, UUID ownerId, UUID collectionId) {
        CollectionEntity original =
                collections.findByIdAndAccountId(collectionId, ownerId).orElseThrow(CollectionNotFoundException::new);
        List<PlacedThing> visible = thingsForOthers.find(ownerId, collectionId);
        Set<UUID> copiesOff = accountId.equals(ownerId)
                ? Set.of()
                : copyRules.findOff(
                        ownerId,
                        visible.stream().map(placed -> placed.thing().id()).toList());
        List<ThingReference> wanted = visible.stream()
                .filter(placed -> !copiesOff.contains(placed.thing().id()))
                .map(SaveCopyService::referenceOf)
                .toList();

        return transactions.execute(_ -> {
            Map<ThingReference, ThingReference> copies = things.save(ownerId, wanted, accountId);
            UUID copyId = fullCollections.create(
                    accountId,
                    original.getName(),
                    original.getDescription(),
                    original.isHasSteps(),
                    findParts(collectionId, visible, copies));

            copyLook(original, accountId, copyId);

            if (!accountId.equals(ownerId)) {
                events.publishEvent(new CollectionSaved(collectionId, accountId));
            }

            return new SavedCopy(AccessKind.COLLECTION, copyId, findLeftOut(visible, copies, copiesOff));
        });
    }

    private void copyLook(CollectionEntity original, UUID accountId, UUID copyId) {
        CollectionEntity copy =
                collections.findByIdAndAccountId(copyId, accountId).orElseThrow(CollectionNotFoundException::new);
        UUID pictureId = original.getCoverPictureId();

        copy.lookLike(original.getLook());
        copy.coverWith(
                original.getCoverPattern(),
                pictureId == null
                        ? null
                        : coverCopies
                                .copy(original.getAccountId(), pictureId, accountId)
                                .orElse(null));
    }

    /** The same headings and the same order as in the original. A heading without any copy is missing. */
    private List<Part> findParts(
            UUID collectionId, List<PlacedThing> visible, Map<ThingReference, ThingReference> copies) {
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(null, copiesIn(null, visible, copies)));
        sections.findIn(collectionId)
                .forEach(section -> parts.add(new Part(section.title(), copiesIn(section.id(), visible, copies))));

        return parts.stream().filter(part -> !part.things().isEmpty()).toList();
    }

    private static List<ThingReference> copiesIn(
            UUID sectionId, List<PlacedThing> visible, Map<ThingReference, ThingReference> copies) {
        return visible.stream()
                .filter(placed -> Objects.equals(placed.place().sectionId(), sectionId))
                .map(placed -> copies.get(referenceOf(placed)))
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<LeftOut> findLeftOut(
            List<PlacedThing> visible, Map<ThingReference, ThingReference> copies, Set<UUID> copiesOff) {
        List<LeftOut> leftOut = new ArrayList<>();

        for (PlacedThing placed : visible) {
            ThingKind kind = placed.thing().kind();
            String name = placed.thing().name();

            if (copiesOff.contains(placed.thing().id())) {
                leftOut.add(new LeftOut(name, Reason.COPIES_OFF));
            } else if (copies.containsKey(referenceOf(placed))) {
                continue;
            } else if (kind == ThingKind.FILE) {
                leftOut.add(new LeftOut(name, Reason.NO_SPACE));
            } else if (kind == ThingKind.LINK || kind == ThingKind.TEXT) {
                leftOut.add(new LeftOut(name, Reason.PROTECTED));
            }

            // Everything else is gone since a moment ago, so there is nothing to say.
        }

        return leftOut;
    }

    private static ThingReference referenceOf(PlacedThing placed) {
        return AllThings.referenceOf(placed.place());
    }

    /** All kinds except the collection itself have the same names. */
    private static AccessKind accessKindOf(ThingReference thing) {
        return AccessKind.valueOf(thing.kind().name());
    }
}
