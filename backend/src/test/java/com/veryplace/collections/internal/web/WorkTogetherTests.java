package com.veryplace.collections.internal.web;

import static com.veryplace.collections.ThingKind.BOOKMARK;
import static com.veryplace.collections.ThingKind.FILE;
import static com.veryplace.collections.ThingKind.LINK;
import static com.veryplace.collections.ThingKind.NOTE;
import static com.veryplace.collections.ThingKind.TASK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.account.AccountDataRemover;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.CollectionHistory;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionOperations;

/** Mia edits a collection of Asha. */
@AppTest
class WorkTogetherTests {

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
    CollectionHistory history;

    @Autowired
    List<AccountDataRemover> removers;

    @Autowired
    TransactionOperations transactions;

    TestUser asha;
    TestUser mia;
    String trip;

    @BeforeEach
    void shareACollection() throws Exception {
        asha = users.createAndLogIn();
        mia = users.createAndLogIn();
        trip = collections.create(asha, "Trip");
        give(mia, Right.EDIT);
    }

    @Test
    void whatAnEditorMakesBelongsToTheOwner() throws Exception {
        String note = idOf(create(mia, "/api/v1/notes", "{\"title\": \"Hotels\"}"), "$.id");
        String task = idOf(create(mia, "/api/v1/tasks", "{\"title\": \"Book it\"}"), "$.id");
        String bookmark = idOf(
                create(mia, "/api/v1/bookmarks", "{\"url\": \"https://a.example/map\", \"title\": \"Map\"}"),
                "$.bookmark.id");
        String file = idOf(upload(mia, trip), "$.id");

        assertThat(collections.read(asha, trip, "id")).containsExactly(note, task, bookmark, file);
        assertThat(collections.read(mia, trip, "id")).containsExactly(note, task, bookmark, file);

        for (String table : List.of("notes", "tasks", "bookmarks", "files")) {
            assertThat(countIn(table, mia)).as(table).isZero();
            assertThat(countIn(table, asha)).as(table).isEqualTo(1);
        }
    }

    @Test
    void everybodySeesWhoAddedSomething() throws Exception {
        create(mia, "/api/v1/notes", "{\"title\": \"Hotels\"}");
        collections.addNew(asha, trip, NOTE, "Flights");

        collections
                .open(asha, trip)
                .andExpect(jsonPath("$.things[0].addedBy.isMe").value(false))
                .andExpect(jsonPath("$.things[0].addedBy.person.name").isNotEmpty())
                .andExpect(jsonPath("$.things[1].addedBy").value(nullValue()));
        collections
                .open(mia, trip)
                .andExpect(jsonPath("$.things[0].addedBy.isMe").value(true))
                .andExpect(jsonPath("$.things[0].addedBy.person").value(nullValue()));
    }

    @Test
    void aViewerAndAStrangerCannotMakeAnything() throws Exception {
        TestUser viewer = users.createAndLogIn();
        TestUser stranger = users.createAndLogIn();
        give(viewer, Right.VIEW);

        for (String address : List.of("/api/v1/notes", "/api/v1/tasks")) {
            create(viewer, address, "{\"title\": \"Hotels\"}").andExpect(status().isForbidden());
            create(stranger, address, "{\"title\": \"Hotels\"}").andExpect(status().isNotFound());
        }

        create(viewer, "/api/v1/bookmarks", "{\"url\": \"https://a.example\"}").andExpect(status().isForbidden());
        create(stranger, "/api/v1/bookmarks", "{\"url\": \"https://a.example\"}")
                .andExpect(status().isNotFound());
        upload(viewer, trip).andExpect(status().isForbidden());
        upload(stranger, trip).andExpect(status().isNotFound());

        for (String table : List.of("notes", "tasks", "bookmarks", "files")) {
            for (TestUser user : List.of(asha, viewer, stranger)) {
                assertThat(countIn(table, user)).as(table).isZero();
            }
        }
    }

    @Test
    void theOwnerCanMakeSomethingInTheCollectionToo() throws Exception {
        String note = idOf(create(asha, "/api/v1/notes", "{\"title\": \"Hotels\"}"), "$.id");

        create(asha, "/api/v1/bookmarks", "{\"url\": \"https://a.example\", \"title\": \"A\"}");
        String bookmark = idOf(create(asha, "/api/v1/bookmarks", "{\"url\": \"https://a.example\"}"), "$.bookmark.id");

        assertThat(collections.read(asha, trip, "id")).containsExactly(note, bookmark);
    }

    /** "Can add": everything new, and changes only to the own things. */
    @Test
    void whoMayOnlyAddChangesOnlyTheOwnThings() throws Exception {
        TestUser ravi = users.createAndLogIn();
        give(ravi, Right.ADD);
        String ofAsha = collections.addNew(asha, trip, NOTE, "Flights");
        String own = idOf(create(ravi, "/api/v1/notes", "{\"title\": \"Hotels\"}"), "$.id");

        mvc.perform(get("/api/v1/notes/" + own).with(ravi))
                .andExpect(jsonPath("$.access.right").value("EDIT"));
        mvc.perform(get("/api/v1/notes/" + ofAsha).with(ravi))
                .andExpect(jsonPath("$.access.right").value("VIEW"));

        String places = "/api/v1/collections/" + trip + "/things/";
        mvc.perform(delete(places + collections.findPlace(asha, trip, ofAsha)).with(ravi))
                .andExpect(status().isForbidden());
        mvc.perform(delete(places + collections.findPlace(asha, trip, own)).with(ravi))
                .andExpect(status().isNoContent());
        assertThat(collections.read(asha, trip, "id")).containsExactly(ofAsha);
    }

    @Test
    void tagsAndAReminderOfAnEditorAreLeftOut() throws Exception {
        String tag = idOf(send(mia, post("/api/v1/tags"), "{\"name\": \"travel\"}"), "$.id");
        String task = idOf(create(mia, "/api/v1/tasks", """
                {"title": "Book it", "due": {"date": "2030-01-01"}, "reminder": {"kind": "DAY_BEFORE"}, "tagIds": ["%s"]}
                """.formatted(tag)), "$.id");

        mvc.perform(get("/api/v1/tasks/" + task).with(asha))
                .andExpect(jsonPath("$.due.date").value("2030-01-01"))
                .andExpect(jsonPath("$.reminder").value(nullValue()))
                .andExpect(jsonPath("$.tagIds", empty()));
    }

    @Test
    void anOwnThingOfAnEditorGoesInAsACopy() throws Exception {
        for (ThingKind kind : List.of(NOTE, TASK, BOOKMARK, FILE)) {
            String original = collections.createThing(mia, kind, "plan-" + kind);

            collections.add(mia, trip, kind, original).andExpect(status().isNoContent());

            String copy = collections.read(asha, trip, "id").getLast();
            assertThat(copy).isNotEqualTo(original);
            assertThat(collections.read(asha, trip, "name").getLast()).isEqualTo("plan-" + kind);
        }

        for (String table : List.of("notes", "tasks", "bookmarks", "files")) {
            assertThat(countIn(table, mia)).as(table).isEqualTo(1);
            assertThat(countIn(table, asha)).as(table).isEqualTo(1);
        }

        String fileCopy = collections.read(asha, trip, "id").getLast();
        mvc.perform(get("/api/v1/files/" + fileCopy + "/content").with(asha))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    @Test
    void anEditorCannotAddAThingOfTheOwnerOrALink() throws Exception {
        String privateNote = collections.createThing(asha, NOTE, "Diary");
        String link = collections.createThing(mia, LINK, "a.example");

        collections
                .add(mia, trip, NOTE, privateNote)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("THING_NOT_FOUND"));
        collections
                .add(mia, trip, LINK, link)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("THING_WITHOUT_COPY"));

        assertThat(collections.read(asha, trip, "id")).isEmpty();
    }

    @Test
    void anEditorNeverLearnsWhichWebsitesTheOwnerHas() throws Exception {
        String url = "https://secret.example/" + UUID.randomUUID();
        String own = idOf(
                send(asha, post("/api/v1/bookmarks"), "{\"url\": \"%s\", \"title\": \"Mine\"}".formatted(url)),
                "$.bookmark.id");

        String added = idOf(
                create(mia, "/api/v1/bookmarks", "{\"url\": \"%s\", \"title\": \"Hers\"}".formatted(url))
                        .andExpect(jsonPath("$.isNew").value(true)),
                "$.bookmark.id");

        assertThat(added).isNotEqualTo(own);
        // For the owner, the own one is still the only one.
        send(asha, post("/api/v1/bookmarks"), "{\"url\": \"%s\"}".formatted(url))
                .andExpect(jsonPath("$.isNew").value(false))
                .andExpect(jsonPath("$.bookmark.id").value(own));
    }

    @Test
    void theHistoryTellsWhoDidWhat() throws Exception {
        String note = idOf(create(mia, "/api/v1/notes", "{\"title\": \"Hotels\"}"), "$.id");
        String mine = collections.addNew(asha, trip, NOTE, "Flights");
        write(mia, mine, 1, "Flights and trains");
        write(mia, mine, 2, "Trains");
        String place = collections.findPlace(asha, trip, note);
        takeOut(mia, place).andExpect(status().isNoContent());

        openHistory(asha)
                .andExpect(jsonPath("$.items[*].action", contains("TAKEN_OUT", "CHANGED", "ADDED", "ADDED")))
                .andExpect(jsonPath("$.items[*].by.isMe", contains(false, false, true, false)))
                .andExpect(jsonPath("$.items[*].name", contains("Hotels", "Trains", "Trains", "Hotels")))
                .andExpect(jsonPath("$.items[*].canPutBack", contains(true, false, false, false)))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
        openHistory(mia).andExpect(status().isNotFound());
    }

    @Test
    void theHistoryNeverShowsChangesOfPrivateThings() throws Exception {
        String note = collections.addNew(asha, trip, NOTE, "Budget");
        people.give(asha.id(), AccessKind.NOTE, UUID.fromString(note), mia.id(), Right.EDIT);
        keepPrivate(collections.findPlace(asha, trip, note));

        write(mia, note, 1, "New budget");

        openHistory(asha).andExpect(jsonPath("$.items[*].action", contains("ADDED")));
    }

    @Test
    void whatAnOwnerDoesAloneIsNoNews() throws Exception {
        String alone = collections.create(asha, "Alone");
        collections.addNew(asha, alone, NOTE, "Diary");

        mvc.perform(get("/api/v1/collections/" + alone + "/history").with(asha))
                .andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void theHistoryComesInPages() throws Exception {
        UUID owner = jdbc.sql("""
                        INSERT INTO collection_history (collection_id, person_id, action, kind, thing_id)
                        SELECT ?, ?, 'ADDED', 'NOTE', uuidv7() FROM generate_series(1, 25) RETURNING collection_id
                        """)
                .params(UUID.fromString(trip), mia.id())
                .query(UUID.class)
                .list()
                .getFirst();
        assertThat(owner).hasToString(trip);

        String cursor =
                idOf(openHistory(asha).andExpect(jsonPath("$.items.length()").value(20)), "$.nextCursor");

        mvc.perform(get("/api/v1/collections/" + trip + "/history")
                        .param("cursor", cursor)
                        .with(asha))
                .andExpect(jsonPath("$.items.length()").value(5))
                .andExpect(jsonPath("$.items[0].exists").value(false))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void theOwnerPutsBackWhatSomebodyTookOut() throws Exception {
        String first = collections.addNew(asha, trip, NOTE, "First");
        String second = collections.addNew(asha, trip, NOTE, "Second");
        String place = collections.findPlace(asha, trip, first);
        takeOut(mia, place);

        putBack(asha, place).andExpect(status().isNoContent());
        putBack(asha, place).andExpect(status().isNoContent());

        assertThat(collections.read(asha, trip, "id")).containsExactly(first, second);
        openHistory(asha)
                .andExpect(jsonPath("$.items[0].action").value("ADDED"))
                .andExpect(jsonPath("$.items[1].action").value("TAKEN_OUT"))
                .andExpect(jsonPath("$.items[1].canPutBack").value(false));
    }

    @Test
    void anEditorUndoesOnlyTheOwnMistake() throws Exception {
        String note = idOf(create(mia, "/api/v1/notes", "{\"title\": \"Hotels\"}"), "$.id");
        String place = collections.findPlace(asha, trip, note);

        takeOut(asha, place);
        putBack(mia, place)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLACE_NOT_FOUND"));
        putBack(asha, place);

        takeOut(mia, place);
        putBack(mia, place).andExpect(status().isNoContent());

        collections
                .open(mia, trip)
                .andExpect(jsonPath("$.things[0].addedBy.isMe").value(true));
    }

    @Test
    void aPrivateThingIsStillPrivateWhenItComesBack() throws Exception {
        String place = collections.findPlace(asha, trip, collections.addNew(asha, trip, NOTE, "Budget"));
        keepPrivate(place);
        takeOut(asha, place);

        putBack(asha, place).andExpect(status().isNoContent());

        assertThat(collections.read(asha, trip, "placeId")).containsExactly(place);
        assertThat(collections.read(mia, trip, "placeId")).isEmpty();
    }

    @Test
    void theOwnerDeletesWhatOnePersonAdded() throws Exception {
        create(mia, "/api/v1/notes", "{\"title\": \"Hotels\"}");
        upload(mia, trip);
        String mine = collections.addNew(asha, trip, NOTE, "Flights");
        String person =
                idOf(mvc.perform(get("/api/v1/access/COLLECTION/" + trip).with(asha)), "$.people[0].id");
        mvc.perform(delete("/api/v1/access/COLLECTION/" + trip + "/people/" + person)
                .with(asha));

        mvc.perform(delete("/api/v1/collections/" + trip + "/people/" + person + "/things")
                        .with(asha))
                .andExpect(status().isNoContent());

        assertThat(collections.read(asha, trip, "id")).containsExactly(mine);
        mvc.perform(get("/api/v1/trash").with(asha))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void theThingsStayWhenAPersonLeaves() throws Exception {
        String note = idOf(create(mia, "/api/v1/notes", "{\"title\": \"Hotels\"}"), "$.id");
        upload(mia, trip);
        transactions.executeWithoutResult(_ -> removers.forEach(remover -> remover.removeAll(mia.id())));

        collections
                .open(asha, trip)
                .andExpect(jsonPath("$.things.length()").value(2))
                .andExpect(jsonPath("$.things[0].addedBy.isMe").value(false))
                .andExpect(jsonPath("$.things[0].addedBy.person").value(nullValue()));
        openHistory(asha).andExpect(jsonPath("$.items[0].by.person").value(nullValue()));
        mvc.perform(get("/api/v1/notes/" + note).with(asha))
                .andExpect(jsonPath("$.isWrittenByMe").value(false))
                .andExpect(jsonPath("$.writtenBy").value(nullValue()));

        for (String column : List.of("collection_things.added_by", "collection_history.person_id", "files.added_by")) {
            String[] parts = column.split("\\.");
            assertThat(jdbc.sql("SELECT count(*) FROM %s WHERE %s = ?".formatted(parts[0], parts[1]))
                            .param(mia.id())
                            .query(Integer.class)
                            .single())
                    .as(column)
                    .isZero();
        }
    }

    @Test
    void aNoteTellsWhoWroteItLast() throws Exception {
        String note = collections.addNew(asha, trip, NOTE, "Flights");
        write(mia, note, 1, "Trains");

        mvc.perform(get("/api/v1/notes/" + note).with(asha))
                .andExpect(jsonPath("$.isWrittenByMe").value(false))
                .andExpect(jsonPath("$.writtenBy.name").isNotEmpty());
        mvc.perform(get("/api/v1/notes/" + note).with(mia))
                .andExpect(jsonPath("$.isWrittenByMe").value(true))
                .andExpect(jsonPath("$.writtenBy").value(nullValue()));
    }

    @Test
    void anEditorSeesWhoWorksHere() throws Exception {
        TestUser viewer = users.createAndLogIn();
        give(viewer, Right.VIEW);
        people.invite(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), "somebody@example.com", Right.EDIT);
        String others = "/api/v1/access/COLLECTION/" + trip + "/others";

        mvc.perform(get(others).with(mia))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.name").isNotEmpty())
                .andExpect(jsonPath("$.people[*].right", contains("EDIT", "VIEW")))
                .andExpect(jsonPath("$.people[*].isMe", contains(true, false)));
        mvc.perform(get(others).with(viewer)).andExpect(status().isForbidden());
        mvc.perform(get(others).with(users.createAndLogIn())).andExpect(status().isNotFound());
    }

    @Test
    void theHistoryIsGoneAfterNinetyDays() throws Exception {
        create(mia, "/api/v1/notes", "{\"title\": \"Hotels\"}");
        create(mia, "/api/v1/notes", "{\"title\": \"Trains\"}");
        jdbc.sql("""
                        UPDATE collection_history SET happened_at = now() - INTERVAL '91 days'
                        WHERE id = (SELECT id FROM collection_history WHERE collection_id = ? ORDER BY id LIMIT 1)
                        """).param(UUID.fromString(trip)).update();

        history.deleteOld();

        openHistory(asha).andExpect(jsonPath("$.items[*].name", contains("Trains")));
    }

    private void give(TestUser person, Right right) {
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), person.id(), right);
    }

    /** Directly in the collection. */
    private ResultActions create(TestUser user, String address, String body) throws Exception {
        return send(user, post(address).param("collectionId", trip), body);
    }

    private ResultActions upload(TestUser user, String collectionId) throws Exception {
        var file = new MockMultipartFile("file", "ticket.txt", "text/plain", new byte[] {1, 2, 3});

        return mvc.perform(multipart("/api/v1/files")
                .file(file)
                .param("collectionId", collectionId)
                .with(user));
    }

    private void write(TestUser user, String noteId, int version, String title) throws Exception {
        send(
                        user,
                        patch("/api/v1/notes/" + noteId + "/text"),
                        "{\"version\": %d, \"title\": \"%s\"}".formatted(version, title))
                .andExpect(status().isOk());
    }

    private void keepPrivate(String placeId) throws Exception {
        send(asha, patch("/api/v1/collections/" + trip + "/things/" + placeId), "{\"isPrivate\": true}")
                .andExpect(status().isNoContent());
    }

    private ResultActions takeOut(TestUser user, String placeId) throws Exception {
        return mvc.perform(
                delete("/api/v1/collections/" + trip + "/things/" + placeId).with(user));
    }

    private ResultActions putBack(TestUser user, String placeId) throws Exception {
        return mvc.perform(post("/api/v1/collections/" + trip + "/things/" + placeId + "/put-back")
                .with(user));
    }

    private ResultActions openHistory(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/collections/" + trip + "/history").with(user));
    }

    private ResultActions send(TestUser user, MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int countIn(String table, TestUser user) {
        return jdbc.sql("SELECT count(*) FROM %s WHERE account_id = ?".formatted(table))
                .param(user.id())
                .query(Integer.class)
                .single();
    }

    private static String idOf(ResultActions answer, String path) throws Exception {
        return JsonPath.read(
                answer.andExpect(status().is2xxSuccessful())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                path);
    }
}
