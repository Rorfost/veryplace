package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.ClosedThings;
import com.veryplace.access.SharedByOwner;
import com.veryplace.access.ThingDirectory;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.OpenLink;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
                        groupByThing(links.getOrDefault(SharedItemKind.valueOf(kind.name()), List.of())),
                        people.getOrDefault(kind, List.of())))
                .sorted(Comparator.comparing(OpenDoor::sharedAt).reversed())
                .toList();

        return new OpenDoors(
                doors,
                access.countPeople(ownerId, findOpenForPeople(doors)),
                links.getOrDefault(SharedItemKind.LINK, List.of()).size(),
                links.getOrDefault(SharedItemKind.TEXT, List.of()).size());
    }

    private static Set<UUID> findOpenForPeople(List<OpenDoor> doors) {
        return doors.stream()
                .filter(door -> door.people() > 0 && !door.isClosed())
                .map(OpenDoor::itemId)
                .collect(Collectors.toSet());
    }

    /**
     * From now on, only the owner can open the thing here. People can still open it through a shared collection.
     *
     * @throws ThingNotFoundException when the user has no such thing
     */
    @Transactional
    public void close(UUID ownerId, AccessKind kind, UUID itemId) {
        checkExists(ownerId, kind, itemId);
        boolean hadLink = sharing.closeLinksTo(ownerId, itemId);
        closedThings.close(ownerId, kind, itemId, hadLink);
    }

    /** The same people and the same link work again. */
    @Transactional
    public void open(UUID ownerId, AccessKind kind, UUID itemId) {
        checkExists(ownerId, kind, itemId);

        if (closedThings.open(ownerId, kind, itemId)) {
            sharing.openLinksTo(ownerId, itemId);
        }
    }

    private void checkExists(UUID ownerId, AccessKind kind, UUID itemId) {
        if (!KINDS.contains(kind)
                || !things.findNames(ownerId, kind, List.of(itemId)).containsKey(itemId)) {
            throw new ThingNotFoundException();
        }
    }

    /** The keys are the IDs of the things. A thing can have many links. */
    private static Map<UUID, List<SharedItem>> groupByThing(List<OpenLink> links) {
        return links.stream()
                .collect(Collectors.groupingBy(
                        OpenLink::contentId, Collectors.mapping(OpenLink::item, Collectors.toList())));
    }

    private Stream<OpenDoor> findDoors(
            UUID ownerId, AccessKind kind, Map<UUID, List<SharedItem>> links, List<SharedByOwner> people) {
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
                        links.getOrDefault(thing.getKey(), List.of()),
                        peopleOf.get(thing.getKey()),
                        closed.contains(thing.getKey())));
    }

    private static OpenDoor describe(
            AccessKind kind, UUID itemId, String name, List<SharedItem> open, SharedByOwner people, boolean isClosed) {
        List<SharedItem> links =
                open.stream().filter(link -> link.role() != LinkRole.COLLECT).toList();

        Instant sharedAt = Stream.concat(
                        open.stream().map(SharedItem::createdAt),
                        Stream.ofNullable(people).map(SharedByOwner::sharedAt))
                .max(Comparator.naturalOrder())
                // A closed thing without people, whose link is off.
                .orElse(Instant.EPOCH);

        return new OpenDoor(
                kind,
                itemId,
                name,
                !links.isEmpty(),
                links.size(),
                links.size() < open.size(),
                links.stream().anyMatch(SharedItem::visitorsCanEdit),
                people == null ? 0 : people.people(),
                isClosed,
                sharedAt);
    }
}
