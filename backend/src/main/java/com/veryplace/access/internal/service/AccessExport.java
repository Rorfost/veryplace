package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.SharedByOwner;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.access.internal.persistence.BlockedPerson;
import com.veryplace.access.internal.service.SharedWithMe.SharedThing;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Who can open the things of the user, and what other people share with the user. */
@Component
@RequiredArgsConstructor
class AccessExport implements ExportPart {

    private final AccessPeopleRepository people;
    private final SharedWithMeService sharedWithMe;
    private final BlockedPeople blocked;
    private final ThingDirectory things;
    private final AccountService accounts;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "shared-by-me", people.findSharedBy(accountId).stream().flatMap(shared -> describe(accountId, shared)));
        files.addJsonList("shared-with-me", readSharedWithMe(accountId).map(SharedWithMeItem::from));
        files.addJsonList("blocked-people", findBlocked(accountId));
    }

    private Stream<SharedByMeItem> describe(UUID ownerId, SharedByOwner shared) {
        String name = things.findNames(ownerId, shared.kind(), List.of(shared.itemId()))
                .get(shared.itemId());

        // It is in the trash.
        if (name == null) {
            return Stream.empty();
        }

        List<AccessPerson> found = people.findPeople(ownerId, shared.kind(), shared.itemId());
        Map<UUID, Person> profiles = accounts.findPeople(found.stream()
                .map(AccessPerson::accountId)
                .filter(Objects::nonNull)
                .toList());

        return Stream.of(new SharedByMeItem(
                shared.kind(),
                name,
                found.stream()
                        .filter(person -> person.email() != null || profiles.containsKey(person.accountId()))
                        .map(person -> ExportedPerson.from(person, profiles.get(person.accountId())))
                        .toList()));
    }

    private Stream<SharedThing> readSharedWithMe(UUID accountId) {
        return Stream.iterate(
                        sharedWithMe.find(accountId, null),
                        Objects::nonNull,
                        page -> page.next() == null ? null : sharedWithMe.find(accountId, page.next()))
                .flatMap(page -> page.things().stream());
    }

    private Stream<BlockedPersonItem> findBlocked(UUID accountId) {
        List<UUID> ids =
                blocked.find(accountId).stream().map(BlockedPerson::blockedId).toList();

        return accounts.findPeople(ids).values().stream()
                .map(person -> new BlockedPersonItem(person.name(), person.username()));
    }

    private record SharedByMeItem(AccessKind kind, String name, List<ExportedPerson> people) {}

    /** @param email only for an invitation that nobody opened yet */
    private record ExportedPerson(String name, String username, String email, Right right, Instant since) {

        static ExportedPerson from(AccessPerson person, Person profile) {
            return new ExportedPerson(
                    profile == null ? null : profile.name(),
                    profile == null ? null : profile.username(),
                    person.email(),
                    person.right(),
                    person.givenAt());
        }
    }

    private record SharedWithMeItem(
            AccessKind kind, String name, String ownerName, String ownerUsername, Right right, Instant since) {

        static SharedWithMeItem from(SharedThing thing) {
            return new SharedWithMeItem(
                    thing.access().kind(),
                    thing.name(),
                    thing.owner().name(),
                    thing.owner().username(),
                    thing.access().right(),
                    thing.access().givenAt());
        }
    }

    private record BlockedPersonItem(String name, String username) {}
}
