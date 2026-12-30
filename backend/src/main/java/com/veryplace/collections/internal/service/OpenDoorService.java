package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.ClosedThings;
import com.veryplace.access.SharedByOwner;
import com.veryplace.access.ThingDirectory;
import com.veryplace.sharing.OpenLink;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Answers the question "What can other people see?" for a user, and closes each door. It is in this module, because this one
 * knows the things, their links and their people.
 */
@Service
@RequiredArgsConstructor
public class OpenDoorService {

    private static final List<AccessKind> KINDS = List.of(AccessKind.COLLECTION, AccessKind.NOTE, AccessKind.FILE);

    private final AccessService access;
    private final ClosedThings closedThings;
    private final ThingDirectory things;
    private final SharingService sharing;
    private final SharedFiles files;

    /** Only collections, notes and files have a list of people. Short links and texts are always for others. */
    @Transactional(readOnly = true)
    public OpenDoors find(UUID ownerId) {
        Map<SharedItemKind, List<OpenLink>> links = sharing
                .findOpen(
                        ownerId,
                        List.of(
                                SharedItemKind.COLLECTION,
                                SharedItemKind.NOTE,
                                SharedItemKind.FILE,
                                SharedItemKind.LINK,
                                SharedItemKind.TEXT))
                .stream()
                .collect(Collectors.groupingBy(OpenLink::kind));
        Map<AccessKind, List<SharedByOwner>> people =
                access.findSharedBy(ownerId).stream().collect(Collectors.groupingBy(SharedByOwner::kind));

        List<OpenDoor> doors = KINDS.stream()
                .flatMap(kind -> findDoors(
                        ownerId,
                        kind,
                        findLinks(ownerId, links.getOrDefault(SharedItemKind.valueOf(kind.name()), List.of())),
                        people.getOrDefault(kind, List.of())))
                .sorted(Comparator.comparing(OpenDoor::sharedAt).reversed())
                .toList();

        return new OpenDoors(
                doors,
                links.getOrDefault(SharedItemKind.LINK, List.of()).size(),
                links.getOrDefault(SharedItemKind.TEXT, List.of()).size());
    }

    /**
     * From now on, only the owner can open the thing here. People can still open it through a shared collection.
     *
     * @throws ThingNotFoundException when the user has no such thing
     */
    @Transactional
    public void close(UUID ownerId, AccessKind kind, UUID itemId) {
        checkExists(ownerId, kind, itemId);
        Optional<SharedItem> link =
                findLink(ownerId, kind, itemId).filter(found -> found.status() == SharedItemStatus.ACTIVE);

        link.ifPresent(open -> turnLink(ownerId, open, false));
        closedThings.close(ownerId, kind, itemId, link.isPresent());
    }

    /** The same people and the same link work again. */
    @Transactional
    public void open(UUID ownerId, AccessKind kind, UUID itemId) {
        checkExists(ownerId, kind, itemId);

        if (closedThings.open(ownerId, kind, itemId)) {
            findLink(ownerId, kind, itemId)
                    .filter(found -> found.status() == SharedItemStatus.TURNED_OFF)
                    .ifPresent(link -> turnLink(ownerId, link, true));
        }
    }

    private void turnLink(UUID ownerId, SharedItem link, boolean isOn) {
        sharing.change(ownerId, link.id(), new RuleChanges(null, null, null, null, !isOn));
    }

    private void checkExists(UUID ownerId, AccessKind kind, UUID itemId) {
        if (!KINDS.contains(kind)
                || !things.findNames(ownerId, kind, List.of(itemId)).containsKey(itemId)) {
            throw new ThingNotFoundException();
        }
    }

    private Optional<SharedItem> findLink(UUID ownerId, AccessKind kind, UUID itemId) {
        if (kind != AccessKind.FILE) {
            return Optional.ofNullable(
                    sharing.findLinksTo(ownerId, List.of(itemId)).get(itemId));
        }

        return files.findFilesWithLink(ownerId).entrySet().stream()
                .filter(link -> link.getValue().equals(itemId))
                .findFirst()
                .map(link -> sharing.find(ownerId, link.getKey()));
    }

    /** The keys are the IDs of the things. A file knows its link, and all other links know their thing. */
    private Map<UUID, SharedItem> findLinks(UUID ownerId, List<OpenLink> links) {
        if (links.isEmpty()) {
            return Map.of();
        }

        Map<UUID, UUID> filesWithLink =
                links.getFirst().kind() == SharedItemKind.FILE ? files.findFilesWithLink(ownerId) : Map.of();
        Map<UUID, SharedItem> found = new HashMap<>();

        for (OpenLink link : links) {
            UUID itemId =
                    link.contentId() == null ? filesWithLink.get(link.item().id()) : link.contentId();

            // The file can be in the trash.
            if (itemId != null) {
                found.put(itemId, link.item());
            }
        }

        return found;
    }

    private Stream<OpenDoor> findDoors(
            UUID ownerId, AccessKind kind, Map<UUID, SharedItem> links, List<SharedByOwner> people) {
        Map<UUID, SharedByOwner> peopleOf =
                people.stream().collect(Collectors.toMap(SharedByOwner::itemId, Function.identity()));
        Set<UUID> closed = closedThings.find(ownerId, kind);

        Set<UUID> itemIds = new HashSet<>(links.keySet());
        itemIds.addAll(peopleOf.keySet());
        itemIds.addAll(closed);

        if (itemIds.isEmpty()) {
            return Stream.empty();
        }

        return things.findNames(ownerId, kind, itemIds).entrySet().stream()
                .map(thing -> describe(
                        kind,
                        thing.getKey(),
                        thing.getValue(),
                        links.get(thing.getKey()),
                        peopleOf.get(thing.getKey()),
                        closed.contains(thing.getKey())));
    }

    private static OpenDoor describe(
            AccessKind kind, UUID itemId, String name, SharedItem link, SharedByOwner people, boolean isClosed) {
        Instant sharedAt = Stream.of(link == null ? null : link.createdAt(), people == null ? null : people.sharedAt())
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                // A closed thing without people, whose link is off.
                .orElse(Instant.EPOCH);

        return new OpenDoor(
                kind,
                itemId,
                name,
                link != null,
                link != null && link.visitorsCanEdit(),
                people == null ? 0 : people.people(),
                isClosed,
                sharedAt);
    }
}
