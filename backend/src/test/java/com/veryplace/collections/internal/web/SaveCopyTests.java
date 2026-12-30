package com.veryplace.collections.internal.web;

import static com.veryplace.collections.ThingKind.BOOKMARK;
import static com.veryplace.collections.ThingKind.FILE;
import static com.veryplace.collections.ThingKind.LINK;
import static com.veryplace.collections.ThingKind.NOTE;
import static com.veryplace.collections.ThingKind.TASK;
import static com.veryplace.collections.ThingKind.TEXT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import java.nio.charset.StandardCharsets;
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

/** "Save to my VeryPlace": Mia saves what Asha shares. */
@AppTest
class SaveCopyTests {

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
    SharingService sharing;

    TestUser asha;
    TestUser mia;
    String trip;

    @BeforeEach
    void createACollection() throws Exception {
        asha = users.createAndLogIn();
        mia = users.createAndLogIn();
        trip = collections.create(asha, "Trip");
    }

    // A whole collection

    @Test
    void savesWhatAVisitorSeesInTheSameOrder() throws Exception {
        send(asha, patch(addressOf(trip)), "{\"description\": \"Five days\", \"hasSteps\": true}");
        String note = collections.addNew(asha, trip, NOTE, "Hotels");
        collections.addNew(asha, trip, BOOKMARK, "Trains");
        collections.addNew(asha, trip, FILE, "map.txt");
        keepPrivate(collections.addNew(asha, trip, NOTE, "Budget"));
        String task = collections.addNew(asha, trip, TASK, "Pack");
        send(asha, patch("/api/v1/tasks/" + task), "{\"isDone\": true, \"due\": {\"date\": \"2030-01-01\"}}");
        putBelowAHeading(task, "Before we go");

        String copy = idOf(saveFromLink(mia, visit(trip)).andExpect(jsonPath("$.leftOut", empty())));

        collections
                .open(mia, copy)
                .andExpect(jsonPath("$.name").value("Trip"))
                .andExpect(jsonPath("$.description").value("Five days"))
                .andExpect(jsonPath("$.hasSteps").value(true))
                .andExpect(jsonPath("$.share").value(nullValue()))
                .andExpect(jsonPath("$.sections[*].title", contains("Before we go")))
                .andExpect(jsonPath("$.things[*].name", contains("Hotels", "Trains", "map.txt", "Pack")))
                .andExpect(jsonPath("$.things[3].sectionId").isNotEmpty())
                // The plan of Asha is not the plan of Mia.
                .andExpect(jsonPath("$.things[3].task.isDone").value(false))
                .andExpect(jsonPath("$.things[3].task.dueDate").value(nullValue()));

        // Later changes do not come over, and Asha hears nothing.
        send(asha, patch("/api/v1/notes/" + note + "/text"), "{\"version\": 1, \"title\": \"Changed\"}");
        assertThat(collections.read(mia, copy, "name")).contains("Hotels");
        assertThat(collections.read(asha, trip, "name")).hasSize(5);
    }

    @Test
    void aShortLinkBecomesABookmarkAndATextBecomesANote() throws Exception {
        String link = collections.addNew(asha, trip, LINK, "a.example/hotel");
        collections.addNew(asha, trip, TEXT, "Rules");
        String copy = idOf(saveFromLink(mia, visit(trip)));

        // The link of Asha can close later, and the copy still works.
        send(asha, delete("/api/v1/links/" + link), "");

        collections
                .open(mia, copy)
                .andExpect(jsonPath("$.things[*].kind", contains("BOOKMARK", "NOTE")))
                .andExpect(jsonPath("$.things[0].url").value("https://a.example/hotel"))
                .andExpect(jsonPath("$.things[1].name").value("Rules"));
        mvc.perform(get("/api/v1/notes/" + collections.read(mia, copy, "id").getLast())
                        .with(mia))
                .andExpect(content().string(containsString("Second")));
    }

    @Test
    void saysWhichThingsHaveNoCopy() throws Exception {
        String secret = collections.addNew(asha, trip, TEXT, "Wifi");
        send(asha, patch("/api/v1/texts/" + secret), "{\"password\": \"goa2026\"}");
        String diary = collections.addNew(asha, trip, NOTE, "Diary");
        allowCopies(AccessKind.NOTE, diary, false);
        collections.addNew(asha, trip, NOTE, "Hotels");

        ResultActions saved = saveFromLink(mia, visit(trip))
                .andExpect(jsonPath("$.leftOut[*].reason", contains("PROTECTED", "COPIES_OFF")))
                .andExpect(jsonPath("$.leftOut[1].name").value("Diary"));

        assertThat(collections.read(mia, idOf(saved), "name")).containsExactly("Hotels");
    }

    @Test
    void neverCopiesAFileThatWeStopped() throws Exception {
        String stopped = JsonPath.read(uploadOwnContent(), "$.id");
        collections.add(asha, trip, FILE, stopped);
        String link = JsonPath.read(textOf(send(asha, post("/api/v1/files/" + stopped + "/share"), "{}")), "$.url");
        String key = open(link);
        String saveKey = JsonPath.read(key, "$.saveKey");
        sharing.block(
                jdbc.sql("SELECT shared_item_id FROM files WHERE id = ?")
                        .param(UUID.fromString(stopped))
                        .query(UUID.class)
                        .single(),
                BlockReason.HARMFUL);

        saveFromLink(mia, saveKey).andExpect(status().is4xxClientError());
        assertThat(collections.read(mia, idOf(saveFromLink(mia, visit(trip))), "name"))
                .isEmpty();
        assertThat(count("files", mia)).isZero();
    }

    @Test
    void theSameNameGetsANumber() throws Exception {
        String key = visit(trip);
        collections.create(mia, "trip");

        saveFromLink(mia, key);
        saveFromLink(mia, key);

        mvc.perform(get("/api/v1/collections").with(mia))
                .andExpect(jsonPath("$.items[*].name", containsInAnyOrder("trip", "Trip (2)", "Trip (3)")));
    }

    // One thing

    @Test
    void savesANoteAndAFileFromTheirOwnLinks() throws Exception {
        String note = collections.createThing(asha, NOTE, "Hotels");
        String file = collections.createThing(asha, FILE, "map.txt");

        for (String address : List.of("/api/v1/notes/" + note, "/api/v1/files/" + file)) {
            String link = JsonPath.read(textOf(send(asha, post(address + "/share"), "{}")), "$.url");
            String saveKey = JsonPath.read(open(link), "$.saveKey");

            saveFromLink(mia, saveKey).andExpect(status().isCreated());
        }

        assertThat(count("notes", mia)).isEqualTo(1);
        assertThat(count("files", mia)).isEqualTo(1);
        // Both files use the same content in the storage.
        assertThat(jdbc.sql("SELECT count(DISTINCT storage_key) FROM files WHERE account_id IN (?, ?)")
                        .params(asha.id(), mia.id())
                        .query(Integer.class)
                        .single())
                .isEqualTo(1);
    }

    @Test
    void savesOneThingOfACollectionAndNeverAPrivateOne() throws Exception {
        String website = collections.addNew(asha, trip, BOOKMARK, "Trains");
        String budget = collections.addNew(asha, trip, NOTE, "Budget");
        keepPrivate(budget);
        String key = visit(trip);

        saveInside(mia, key, BOOKMARK, website).andExpect(status().isCreated());
        // Who has the website already keeps the one bookmark.
        saveInside(mia, key, BOOKMARK, website).andExpect(status().isCreated());
        saveInside(mia, key, NOTE, budget).andExpect(status().isNotFound());

        assertThat(count("bookmarks", mia)).isEqualTo(1);
        assertThat(count("notes", mia)).isZero();
    }

    // Who may do it

    @Test
    void peopleInTheListSaveWithoutALink() throws Exception {
        String note = collections.addNew(asha, trip, NOTE, "Hotels");

        saveShared(mia, "COLLECTION", trip).andExpect(status().isNotFound());
        saveShared(mia, "NOTE", note).andExpect(status().isNotFound());

        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), mia.id(), Right.VIEW);

        collections.open(mia, trip).andExpect(jsonPath("$.access.canSaveCopy").value(true));
        saveShared(mia, "COLLECTION", trip).andExpect(status().isCreated());
        saveShared(mia, "NOTE", note).andExpect(status().isCreated());
        assertThat(count("notes", mia)).isEqualTo(2);
    }

    @Test
    void theOwnerTurnsCopiesOffForTheCollectionAndEverythingInIt() throws Exception {
        String note = collections.addNew(asha, trip, NOTE, "Hotels");
        String key = visit(trip);
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), mia.id(), Right.VIEW);

        allowCopies(AccessKind.COLLECTION, trip, false);

        mvc.perform(get("/api/v1/shared-collection").header("X-Visit-Key", key))
                .andExpect(jsonPath("$.canSaveCopy").value(false));
        collections.open(mia, trip).andExpect(jsonPath("$.access.canSaveCopy").value(false));

        for (ResultActions refused : List.of(
                saveFromLink(mia, key),
                saveInside(mia, key, NOTE, note),
                saveShared(mia, "COLLECTION", trip),
                saveShared(mia, "NOTE", note))) {
            refused.andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("COPIES_OFF"));
        }

        allowCopies(AccessKind.COLLECTION, trip, true);
        saveFromLink(mia, key).andExpect(status().isCreated());
    }

    @Test
    void aClosedLinkSavesNothingAndNobodySavesAllDay() throws Exception {
        String key = visit(trip);

        for (int i = 0; i < 20; i++) {
            saveFromLink(mia, key).andExpect(status().isCreated());
        }
        saveFromLink(mia, key).andExpect(status().isTooManyRequests());

        send(asha, delete(addressOf(trip) + "/share"), "");
        saveFromLink(users.createAndLogIn(), key).andExpect(status().is4xxClientError());
    }

    private ResultActions saveFromLink(TestUser user, String key) throws Exception {
        return send(user, post("/api/v1/saved-copies/from-link").header("X-Visit-Key", key), "{}");
    }

    private ResultActions saveInside(TestUser user, String key, ThingKind kind, String id) throws Exception {
        return send(
                user,
                post("/api/v1/saved-copies/from-link").header("X-Visit-Key", key),
                "{\"inside\": {\"kind\": \"%s\", \"id\": \"%s\"}}".formatted(kind, id));
    }

    private ResultActions saveShared(TestUser user, String kind, String id) throws Exception {
        return send(user, post("/api/v1/saved-copies"), "{\"kind\": \"%s\", \"id\": \"%s\"}".formatted(kind, id));
    }

    /** Shares the collection and opens its link. Returns the key of the visit. */
    private String visit(String collectionId) throws Exception {
        String link = JsonPath.read(textOf(send(asha, post(addressOf(collectionId) + "/share"), "{}")), "$.url");

        return JsonPath.read(open(link), "$.collection.visitKey");
    }

    /** As somebody without an account. */
    private String open(String link) throws Exception {
        String code = link.substring(link.indexOf("/s/") + 3);

        return textOf(mvc.perform(post("/api/v1/shared-items/" + code + "/opens")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk()));
    }

    private void allowCopies(AccessKind kind, String id, boolean isAllowed) throws Exception {
        send(asha, patch("/api/v1/access/" + kind + "/" + id), "{\"canBeCopied\": %b}".formatted(isAllowed))
                .andExpect(status().isNoContent());
    }

    private void keepPrivate(String thingId) throws Exception {
        String place = collections.findPlace(asha, trip, thingId);
        send(asha, patch(addressOf(trip) + "/things/" + place), "{\"isPrivate\": true}");
    }

    private void putBelowAHeading(String thingId, String title) throws Exception {
        send(asha, post(addressOf(trip) + "/sections"), "{\"title\": \"%s\"}".formatted(title));
        String section = JsonPath.read(textOf(collections.open(asha, trip)), "$.sections[0].id");
        String place = collections.findPlace(asha, trip, thingId);

        send(asha, patch(addressOf(trip) + "/things/" + place), "{\"sectionId\": \"%s\"}".formatted(section));
    }

    /** Other bytes than all other files, because we stop the same content everywhere. */
    private String uploadOwnContent() throws Exception {
        byte[] bytes = UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8);
        var file = new MockMultipartFile("file", "stopped.txt", "text/plain", bytes);

        return textOf(mvc.perform(multipart("/api/v1/files").file(file).with(asha)));
    }

    private int count(String table, TestUser user) {
        return jdbc.sql("SELECT count(*) FROM %s WHERE account_id = ?".formatted(table))
                .param(user.id())
                .query(Integer.class)
                .single();
    }

    private static String addressOf(String collectionId) {
        return "/api/v1/collections/" + collectionId;
    }

    private ResultActions send(TestUser user, MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String idOf(ResultActions answer) throws Exception {
        return JsonPath.read(textOf(answer.andExpect(status().isCreated())), "$.id");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
