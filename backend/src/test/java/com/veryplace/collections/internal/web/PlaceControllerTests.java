package com.veryplace.collections.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.PlaceService;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class PlaceControllerTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser asha;
    String trips;

    @BeforeEach
    void createCollection() throws Exception {
        asha = users.createAndLogIn();
        trips = collections.create(asha, "Trips");
    }

    @ParameterizedTest
    @EnumSource
    void everyKindCanBeInACollection(ThingKind kind) throws Exception {
        String id = collections.addNew(asha, trips, kind, "goa.example");

        collections
                .open(asha, trips)
                .andExpect(jsonPath("$.things.length()").value(1))
                .andExpect(jsonPath("$.things[0].kind").value(kind.name()))
                .andExpect(jsonPath("$.things[0].id").value(id))
                .andExpect(jsonPath("$.things[0].name").value("goa.example"));
    }

    @Test
    void showsWhatIsSpecialForAKind() throws Exception {
        String task = JsonPath.read(
                send(post("/api/v1/tasks"), """
                        {"title": "Pack", "description": "Two bags", "due": {"date": "2030-01-05", "time": "09:30"}}
                        """).andReturn().getResponse().getContentAsString(), "$.id");
        collections.addNew(asha, trips, ThingKind.FILE, "ticket.txt");
        collections.add(asha, trips, ThingKind.TASK, task);
        collections.addNew(asha, trips, ThingKind.LINK, "goa.example/beach");
        collections.addNew(asha, trips, ThingKind.TEXT, "Code");

        collections
                .open(asha, trips)
                .andExpect(jsonPath("$.things[0].file.contentType").value("text/plain"))
                .andExpect(jsonPath("$.things[0].file.sizeBytes").value(3))
                .andExpect(jsonPath("$.things[1].text").value("Two bags"))
                .andExpect(jsonPath("$.things[1].task.isDone").value(false))
                .andExpect(jsonPath("$.things[1].task.dueDate").value("2030-01-05"))
                .andExpect(jsonPath("$.things[1].task.dueTime").value("09:30:00"))
                .andExpect(jsonPath("$.things[2].url", startsWith("http://localhost:3000/s/")))
                .andExpect(jsonPath("$.things[3].text").value("First\nSecond"));
    }

    @Test
    void neverShowsTheThingsOfSomebodyElse() throws Exception {
        TestUser ravi = users.createAndLogIn();

        for (ThingKind kind : ThingKind.values()) {
            String foreign = collections.createThing(ravi, kind, "ravi.example");

            collections
                    .add(asha, trips, kind, foreign)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("THING_NOT_FOUND"));
        }

        assertThat(collections.read(asha, trips, "id")).isEmpty();
    }

    /** A note cannot come in as a file, and a secret has no kind at all. */
    @Test
    void refusesAWrongKind() throws Exception {
        String note = collections.createThing(asha, ThingKind.NOTE, "Plan");

        collections.add(asha, trips, ThingKind.FILE, note).andExpect(status().isNotFound());
        send(post("/api/v1/collections/%s/things".formatted(trips)), """
                {"things": [{"kind": "SECRET", "id": "%s"}]}
                """.formatted(note))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addsNothingWhenOneThingIsMissing() throws Exception {
        String note = collections.createThing(asha, ThingKind.NOTE, "Plan");

        collections
                .add(asha, trips, ThingKind.NOTE, note, UUID.randomUUID().toString())
                .andExpect(status().isNotFound());

        assertThat(collections.read(asha, trips, "id")).isEmpty();
    }

    @Test
    void aThingThatIsThereAlreadyStaysAtItsPlace() throws Exception {
        String plan = collections.addNew(asha, trips, ThingKind.NOTE, "Plan");
        String list = collections.addNew(asha, trips, ThingKind.NOTE, "List");
        String place = collections.findPlace(asha, trips, plan);
        String more = collections.createThing(asha, ThingKind.NOTE, "More");

        collections.add(asha, trips, ThingKind.NOTE, plan, more, more).andExpect(status().isNoContent());

        assertThat(collections.read(asha, trips, "id")).containsExactly(plan, list, more);
        assertThat(collections.findPlace(asha, trips, plan)).isEqualTo(place);
    }

    @Test
    void aThingCanBeInSeveralCollections() throws Exception {
        String work = collections.create(asha, "Work");
        String plan = collections.addNew(asha, trips, ThingKind.NOTE, "Plan");
        collections.add(asha, work, ThingKind.NOTE, plan).andExpect(status().isNoContent());

        assertThat(collectionsOf(asha, plan)).containsExactlyInAnyOrder(trips, work);
        assertThat(collectionsOf(users.createAndLogIn(), plan)).isEmpty();

        mvc.perform(delete("/api/v1/collections/" + work).with(asha));

        assertThat(collectionsOf(asha, plan)).containsExactly(trips);
    }

    @Test
    void takingAThingOutDoesNotDeleteIt() throws Exception {
        String plan = collections.addNew(asha, trips, ThingKind.NOTE, "Plan");
        String place = collections.findPlace(asha, trips, plan);

        remove(place).andExpect(status().isNoContent());

        assertThat(collections.read(asha, trips, "id")).isEmpty();
        mvc.perform(get("/api/v1/notes/" + plan).with(asha)).andExpect(status().isOk());
        remove(place)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLACE_NOT_FOUND"));
    }

    // The order

    @Test
    void movesAThing() throws Exception {
        String a = collections.addNew(asha, trips, ThingKind.NOTE, "A");
        String b = collections.addNew(asha, trips, ThingKind.TASK, "B");
        String c = collections.addNew(asha, trips, ThingKind.FILE, "C");

        move(c, null).andExpect(status().isNoContent());
        assertThat(collections.read(asha, trips, "name")).containsExactly("C", "A", "B");

        move(c, a).andExpect(status().isNoContent());
        assertThat(collections.read(asha, trips, "name")).containsExactly("A", "C", "B");

        move(a, b).andExpect(status().isNoContent());
        assertThat(collections.read(asha, trips, "name")).containsExactly("C", "B", "A");

        move(b, b).andExpect(status().isNoContent());
        assertThat(collections.read(asha, trips, "name")).containsExactly("C", "B", "A");
    }

    @Test
    void cannotMoveBehindAPlaceOfAnotherCollection() throws Exception {
        String work = collections.create(asha, "Work");
        String plan = collections.addNew(asha, trips, ThingKind.NOTE, "Plan");
        String other = collections.addNew(asha, work, ThingKind.NOTE, "Other");

        patchPlace(
                        collections.findPlace(asha, trips, plan),
                        "\"%s\"".formatted(collections.findPlace(asha, work, other)))
                .andExpect(status().isNotFound());
    }

    // The trash

    @ParameterizedTest
    @EnumSource(names = {"NOTE", "FILE", "BOOKMARK", "TASK"})
    void aThingInTheTrashIsHiddenAndComesBackAtItsPlace(ThingKind kind) throws Exception {
        String address = "/api/v1/" + kind.name().toLowerCase(Locale.ROOT) + "s/";
        collections.addNew(asha, trips, ThingKind.TEXT, "First");
        String thing = collections.addNew(asha, trips, kind, "Middle");
        collections.addNew(asha, trips, ThingKind.TEXT, "Last");

        mvc.perform(delete(address + thing).with(asha)).andExpect(status().isNoContent());
        assertThat(collections.read(asha, trips, "name")).containsExactly("First", "Last");
        collections.add(asha, collections.create(asha, "Work"), kind, thing).andExpect(status().isNotFound());

        mvc.perform(post(address + thing + "/restore").with(asha)).andExpect(status().isOk());
        assertThat(collections.read(asha, trips, "name")).containsExactly("First", "Middle", "Last");
    }

    @ParameterizedTest
    @EnumSource
    void aThingThatIsGoneForGoodLeavesNoPlace(ThingKind kind) throws Exception {
        String thing = collections.addNew(asha, trips, kind, "goa.example");
        mvc.perform(delete("/api/v1/" + kind.name().toLowerCase(Locale.ROOT) + "s/" + thing)
                        .with(asha))
                .andExpect(status().isNoContent());

        if (kind != ThingKind.LINK && kind != ThingKind.TEXT) {
            assertThat(countPlacesOf(thing)).isEqualTo(1);
            mvc.perform(delete("/api/v1/trash/" + kind + "/" + thing).with(asha))
                    .andExpect(status().isNoContent());
        }

        assertThat(countPlacesOf(thing)).isZero();
    }

    /** The browser chooses the ID of a note, so another user could choose the one of our file. */
    @Test
    void somebodyElseCannotRemoveAThingWithTheSameId() throws Exception {
        TestUser ravi = users.createAndLogIn();
        String file = collections.addNew(asha, trips, ThingKind.FILE, "ticket.txt");
        mvc.perform(post("/api/v1/notes")
                        .with(ravi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\": \"%s\", \"title\": \"Fake\"}".formatted(file)))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/v1/notes/" + file).with(ravi)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/trash").with(ravi)).andExpect(status().isNoContent());

        assertThat(collections.read(asha, trips, "id")).containsExactly(file);
    }

    // Limits

    @Test
    void aCollectionCanBeFull() throws Exception {
        jdbc.sql("""
                        INSERT INTO collection_things (collection_id, kind, thing_id, position)
                        SELECT ?, 'NOTE', uuidv7(), n FROM generate_series(1, ?) n
                        """)
                .params(UUID.fromString(trips), PlaceService.MAX_THINGS - 1)
                .update();
        collections.addNew(asha, trips, ThingKind.NOTE, "The last one");

        collections
                .add(asha, trips, ThingKind.NOTE, collections.createThing(asha, ThingKind.NOTE, "One more"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COLLECTION_FULL"));
    }

    @Test
    void aThingCanBeInOnly20Collections() throws Exception {
        String plan = collections.createThing(asha, ThingKind.NOTE, "Plan");
        jdbc.sql("""
                        WITH made AS (
                            INSERT INTO collections (account_id, name)
                            SELECT ?, 'Collection ' || n FROM generate_series(1, ?) n RETURNING id)
                        INSERT INTO collection_things (collection_id, kind, thing_id, position)
                        SELECT id, 'NOTE', ?, 1 FROM made
                        """)
                .params(asha.id(), PlaceService.MAX_COLLECTIONS_OF_ONE_THING, UUID.fromString(plan))
                .update();

        collections
                .add(asha, trips, ThingKind.NOTE, plan)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_PLACES"));
    }

    @Test
    void twoAtTheSameMomentBothGoIn() throws Exception {
        String a = collections.createThing(asha, ThingKind.NOTE, "A");
        String b = collections.createThing(asha, ThingKind.NOTE, "B");

        Stream.of(a, b)
                .map(id -> CompletableFuture.runAsync(() -> addWithoutAnError(id)))
                .toList()
                .forEach(CompletableFuture::join);

        assertThat(collections.read(asha, trips, "id")).containsExactlyInAnyOrder(a, b);
    }

    private void addWithoutAnError(String noteId) {
        try {
            collections.add(asha, trips, ThingKind.NOTE, noteId).andExpect(status().isNoContent());
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private ResultActions move(String thing, String afterThing) throws Exception {
        String after = afterThing == null ? "null" : "\"%s\"".formatted(collections.findPlace(asha, trips, afterThing));

        return patchPlace(collections.findPlace(asha, trips, thing), after);
    }

    private ResultActions patchPlace(String place, String after) throws Exception {
        return send(
                patch("/api/v1/collections/%s/things/%s".formatted(trips, place)),
                "{\"afterPlaceId\": %s}".formatted(after));
    }

    private ResultActions remove(String place) throws Exception {
        return mvc.perform(delete("/api/v1/collections/%s/things/%s".formatted(trips, place))
                .with(asha));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(asha).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private List<String> collectionsOf(TestUser user, String noteId) throws Exception {
        String answer = mvc.perform(get("/api/v1/collection-places")
                        .param("kind", "NOTE")
                        .param("thingId", noteId)
                        .with(user))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(answer, "$.items[*].collectionId");
    }

    private long countPlacesOf(String thingId) {
        return jdbc.sql("SELECT count(*) FROM collection_things WHERE thing_id = ?")
                .param(UUID.fromString(thingId))
                .query(Long.class)
                .single();
    }
}
