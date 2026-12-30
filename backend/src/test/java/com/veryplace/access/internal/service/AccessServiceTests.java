package com.veryplace.access.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.common.ItemsDeleted;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * What a right means for each kind of thing. {@link com.veryplace.ownership.OwnershipTests} tries every address with every
 * right.
 */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class AccessServiceTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    PeopleService people;

    @Autowired
    ApplicationEventPublisher events;

    TestUser asha;
    TestUser ravi;
    String trip;

    @BeforeEach
    void createUsers() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        trip = collections.create(asha, "Trip");
    }

    @Test
    void somebodyElseSeesOnlyWhatIsNotForTheOwner() throws Exception {
        String open = collections.addNew(asha, trip, ThingKind.NOTE, "Plan");
        String secret = collections.addNew(asha, trip, ThingKind.NOTE, "Passport");
        collections.addNew(asha, trip, ThingKind.FILE, "setup.exe");
        keepPrivate(secret);
        give(AccessKind.COLLECTION, trip, Right.EDIT);

        collections
                .open(ravi, trip)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access.right").value("EDIT"))
                .andExpect(jsonPath("$.access.owner.name").value("Test user"))
                .andExpect(jsonPath("$.things[*].name", contains("Plan")))
                .andExpect(jsonPath("$.share").isEmpty());

        show(ravi, "notes", open).andExpect(status().isOk());
        show(ravi, "notes", secret).andExpect(status().isNotFound());

        // Also when an editor knows the place of a private thing.
        String place = collections.findPlace(asha, trip, secret);
        String address = "/api/v1/collections/%s/things/%s".formatted(trip, place);
        mvc.perform(delete(address).with(ravi)).andExpect(status().isNotFound());
        change(ravi, address, "{\"afterPlaceId\": null}").andExpect(status().isNotFound());
    }

    @Test
    void anEditorCannotDecideWhatIsPrivate() throws Exception {
        String note = collections.addNew(asha, trip, ThingKind.NOTE, "Plan");
        give(AccessKind.COLLECTION, trip, Right.EDIT);
        String place = collections.findPlace(asha, trip, note);

        change(ravi, "/api/v1/collections/%s/things/%s".formatted(trip, place), "{\"isPrivate\": true}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RIGHT_TOO_LOW"));
    }

    @Test
    void theHighestRightCounts() throws Exception {
        String note = collections.addNew(asha, trip, ThingKind.NOTE, "Plan");
        String work = collections.create(asha, "Work");
        collections.add(asha, work, ThingKind.NOTE, note).andExpect(status().isNoContent());

        give(AccessKind.NOTE, note, Right.VIEW);
        give(AccessKind.COLLECTION, trip, Right.VIEW);
        rightFor(note).andExpect(jsonPath("$.access.right").value("VIEW"));

        give(AccessKind.COLLECTION, work, Right.EDIT);
        rightFor(note).andExpect(jsonPath("$.access.right").value("EDIT"));

        UUID personId = people.findPeople(asha.id(), AccessKind.COLLECTION, UUID.fromString(work))
                .getFirst()
                .id();
        people.takeAway(asha.id(), AccessKind.COLLECTION, UUID.fromString(work), personId);
        rightFor(note).andExpect(jsonPath("$.access.right").value("VIEW"));
    }

    @Test
    void aThingOutsideOfTheCollectionStaysClosed() throws Exception {
        String note = collections.addNew(asha, trip, ThingKind.NOTE, "Plan");
        give(AccessKind.COLLECTION, trip, Right.EDIT);
        rightFor(note).andExpect(status().isOk());

        String place = collections.findPlace(asha, trip, note);
        mvc.perform(delete("/api/v1/collections/%s/things/%s".formatted(trip, place))
                        .with(ravi))
                .andExpect(status().isNoContent());

        rightFor(note).andExpect(status().isNotFound());
        show(asha, "notes", note).andExpect(status().isOk());
    }

    /** Ravi can put the ID of a note of Asha nowhere, and a collection of Ravi never opens it. */
    @Test
    void onlyCollectionsOfTheOwnerCount() throws Exception {
        String note = collections.createThing(asha, ThingKind.NOTE, "Plan");
        UUID own = TestCollections.insertWith(jdbc, ravi.id(), ThingKind.NOTE, UUID.fromString(note));
        people.give(ravi.id(), AccessKind.COLLECTION, own, asha.id(), Right.EDIT);

        rightFor(note).andExpect(status().isNotFound());
        collections.open(ravi, own.toString()).andExpect(jsonPath("$.things", empty()));
    }

    @Test
    void theOwnerKeepsReminderTagsAndLink() throws Exception {
        String task = collections.addNew(asha, trip, ThingKind.TASK, "Book hotel");
        change(asha, "/api/v1/tasks/" + task, """
                {"due": {"date": "2050-05-01", "time": null}, "reminder": {"kind": "DAY_BEFORE"}}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reminder").isNotEmpty());
        String website = collections.addNew(asha, trip, ThingKind.BOOKMARK, "Trains");
        give(AccessKind.COLLECTION, trip, Right.EDIT);

        show(ravi, "tasks", task)
                .andExpect(jsonPath("$.due.date").value("2050-05-01"))
                .andExpect(jsonPath("$.reminder").isEmpty());
        change(ravi, "/api/v1/tasks/" + task, "{\"reminder\": null}").andExpect(status().isForbidden());
        change(ravi, "/api/v1/tasks/" + task, "{\"tagIds\": []}").andExpect(status().isForbidden());

        show(ravi, "bookmarks", website).andExpect(jsonPath("$.collectionIds", empty()));
        change(ravi, "/api/v1/bookmarks/" + website, "{\"url\": \"evil.example\"}")
                .andExpect(status().isForbidden());
        change(ravi, "/api/v1/bookmarks/" + website, "{\"description\": \"Slow\"}")
                .andExpect(status().isOk());
    }

    @Test
    void refusesWhatMakesNoSense() throws Exception {
        String file = collections.createThing(asha, ThingKind.FILE, "tickets.pdf");
        String task = collections.createThing(asha, ThingKind.TASK, "Book hotel");

        assertThatThrownBy(() -> give(AccessKind.FILE, file, Right.EDIT)).isInstanceOf(RightNotPossibleException.class);
        assertThatThrownBy(() -> give(AccessKind.COLLECTION, trip, Right.OWNER))
                .isInstanceOf(RightNotPossibleException.class);
        assertThatThrownBy(() -> give(AccessKind.COLLECTION, trip, Right.ADD))
                .isInstanceOf(RightNotPossibleException.class);
        assertThatThrownBy(() -> give(AccessKind.TASK, task, Right.VIEW))
                .isInstanceOf(SharedThingNotFoundException.class);
        assertThatThrownBy(() ->
                        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), asha.id(), Right.VIEW))
                .isInstanceOf(OwnAccessException.class);
        assertThatThrownBy(() ->
                        people.give(ravi.id(), AccessKind.COLLECTION, UUID.fromString(trip), ravi.id(), Right.VIEW))
                .isInstanceOf(SharedThingNotFoundException.class);
    }

    @Test
    void hasALimitForPeople() {
        for (int i = 0; i < PeopleService.MAX_PEOPLE - 1; i++) {
            people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), UUID.randomUUID(), Right.VIEW);
        }

        give(AccessKind.COLLECTION, trip, Right.VIEW);
        assertThatThrownBy(() -> people.give(
                        asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), UUID.randomUUID(), Right.VIEW))
                .isInstanceOf(TooManyPeopleException.class);

        // Who is in the list can still get another right.
        give(AccessKind.COLLECTION, trip, Right.EDIT);
        assertThat(people.findPeople(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip)))
                .hasSize(PeopleService.MAX_PEOPLE)
                .anyMatch(person -> person.accountId().equals(ravi.id()) && person.right() == Right.EDIT);
    }

    @Test
    void forgetsThePeopleOfAThingThatIsGoneForGood() {
        give(AccessKind.COLLECTION, trip, Right.VIEW);

        // The same ID of another owner is another thing.
        events.publishEvent(new ItemsDeleted(ravi.id(), List.of(UUID.fromString(trip))));
        assertThat(countRows()).isEqualTo(1);

        events.publishEvent(new ItemsDeleted(asha.id(), List.of(UUID.fromString(trip))));
        assertThat(countRows()).isZero();
    }

    private long countRows() {
        return jdbc.sql("SELECT count(*) FROM access_people WHERE owner_id = ?")
                .param(asha.id())
                .query(Long.class)
                .single();
    }

    private void give(AccessKind kind, String id, Right right) {
        people.give(asha.id(), kind, UUID.fromString(id), ravi.id(), right);
    }

    private ResultActions rightFor(String note) throws Exception {
        return show(ravi, "notes", note);
    }

    private ResultActions show(TestUser user, String things, String id) throws Exception {
        return mvc.perform(get("/api/v1/%s/%s".formatted(things, id)).with(user));
    }

    private void keepPrivate(String thingId) throws Exception {
        String place = collections.findPlace(asha, trip, thingId);

        change(asha, "/api/v1/collections/%s/things/%s".formatted(trip, place), "{\"isPrivate\": true}")
                .andExpect(status().isNoContent());
    }

    private ResultActions change(TestUser user, String address, String body) throws Exception {
        return mvc.perform(patch(address)
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
