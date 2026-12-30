package com.veryplace.ownership;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Tries every address of an item as somebody who can view it, who can edit it, and whose access has ended. */
@TestComponent
class RoleCheck {

    /** How somebody lost the access again. */
    enum End {
        TAKEN_AWAY,
        OWNER_BLOCKED,
        OWNER_DELETED,
        IN_THE_TRASH
    }

    private final OwnershipCheck ownership;
    private final PeopleService people;
    private final TestUsers users;
    private final JdbcClient jdbc;

    RoleCheck(OwnershipCheck ownership, PeopleService people, TestUsers users, JdbcClient jdbc) {
        this.ownership = ownership;
        this.people = people;
        this.users = users;
        this.jdbc = jdbc;
    }

    void check(SharedPrivateItem item) throws Exception {
        TestUser person = users.createAndLogIn();
        List<ApiAddress> addresses = ownership.addressesOf(item);

        assertThat(addresses.stream().map(ApiAddress::toString))
                .as("rights() of %s has an address that does not exist", item.address())
                .containsAll(item.rights().keySet());

        for (ApiAddress address : addresses) {
            for (Right right : List.of(Right.VIEW, Right.EDIT)) {
                checkRight(item, address, person, right);
            }

            for (End end : End.values()) {
                checkEnd(item, address, person, end);
            }
        }
    }

    private void checkRight(SharedPrivateItem item, ApiAddress address, TestUser person, Right asked) throws Exception {
        TestUser owner = users.createAndLogIn();
        String created = item.createFor(address.toString(), owner.id());
        Shared shared = item.sharedFor(created, owner.id());

        Right right =
                shared.kind().highest().includes(asked) ? asked : shared.kind().highest();
        people.give(owner.id(), shared.kind(), shared.id(), person.id(), right);

        String before = ownership.whatTheOwnerSees(item, created, owner);
        int status = ownership.send(item, address, created, person).getStatus();
        Right needed = item.rights().getOrDefault(address.toString(), Right.OWNER);

        if (right.includes(needed)) {
            assertThat(status)
                    .as("%s must work with the right %s", address, right)
                    .isBetween(200, 299);

            return;
        }

        assertThat(status)
                .as("%s must not work with the right %s", address, right)
                .isIn(403, 404);
        assertThat(ownership.whatTheOwnerSees(item, created, owner))
                .as("%s must change nothing with the right %s", address, right)
                .isEqualTo(before);
    }

    private void checkEnd(SharedPrivateItem item, ApiAddress address, TestUser person, End end) throws Exception {
        TestUser owner = users.createAndLogIn();
        String created = item.createFor(address.toString(), owner.id());
        Shared shared = item.sharedFor(created, owner.id());
        people.give(
                owner.id(),
                shared.kind(),
                shared.id(),
                person.id(),
                shared.kind().highest());

        switch (end) {
            case TAKEN_AWAY -> takeAway(owner, shared, person);
            case OWNER_BLOCKED -> changeAccount(owner, "blocked_at = now(), block_reason = 'SPAM'");
            case OWNER_DELETED -> changeAccount(owner, "deleted_at = now()");
            case IN_THE_TRASH -> moveToTrash(shared);
        }

        assertThat(ownership.send(item, address, created, person).getStatus())
                .as("%s must answer 404 after the access has ended: %s", address, end)
                .isEqualTo(404);
    }

    private void takeAway(TestUser owner, Shared shared, TestUser person) {
        UUID personId = people.findPeople(owner.id(), shared.kind(), shared.id()).stream()
                .filter(found -> found.accountId().equals(person.id()))
                .findFirst()
                .orElseThrow()
                .id();

        people.takeAway(owner.id(), shared.kind(), shared.id(), personId);
    }

    private void changeAccount(TestUser owner, String change) {
        jdbc.sql("UPDATE accounts SET %s WHERE id = ?".formatted(change))
                .param(owner.id())
                .update();
    }

    private void moveToTrash(Shared shared) {
        String table = switch (shared.kind()) {
            case COLLECTION -> "collections";
            case NOTE -> "notes";
            case FILE -> "files";
            default -> throw new IllegalArgumentException(shared.kind().name());
        };

        jdbc.sql("UPDATE %s SET deleted_at = now() WHERE id = ?".formatted(table))
                .param(shared.id())
                .update();
    }
}
