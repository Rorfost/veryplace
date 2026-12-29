package com.veryplace.trash;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/** The same rules for every kind of item. A new kind in {@link TrashKind} needs only its lines at the end. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class
})
@SpringBootTest
@AutoConfigureMockMvc
class TrashTests {

    private static final String TRASH = "/api/v1/trash";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    RateLimiter rateLimiter;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    // Every kind

    @ParameterizedTest
    @EnumSource
    void aDeletedItemIsOnlyInTheTrash(TrashKind kind) throws Exception {
        String id = createAndDelete(kind);

        open(kind, id).andExpect(status().isNotFound());
        assertThat(textOf(mvc.perform(get(addressOf(kind)).with(asha)))).doesNotContain(id);

        String trash = showTrash(asha, null);
        assertThat(JsonPath.<List<Object>>read(trash, "$.items")).hasSize(1);
        assertThat(JsonPath.<String>read(trash, "$.items[0].id")).isEqualTo(id);
        assertThat(JsonPath.<String>read(trash, "$.items[0].kind")).isEqualTo(kind.name());
        assertThat(JsonPath.<String>read(trash, "$.items[0].name")).isEqualTo("Trip to Goa");
        assertThat(JsonPath.<Object>read(trash, "$.nextCursor")).isNull();

        Instant deletedAt = Instant.parse(JsonPath.read(trash, "$.items[0].deletedAt"));
        Instant restoreUntil = Instant.parse(JsonPath.read(trash, "$.items[0].restoreUntil"));
        assertThat(Duration.between(deletedAt, restoreUntil)).isEqualTo(Duration.ofDays(30));
    }

    @ParameterizedTest
    @EnumSource
    void aRestoredItemIsBackAsItWas(TrashKind kind) throws Exception {
        String id = create(kind);
        String before = textOf(open(kind, id));
        deleteNormally(kind, id);

        restore(kind, id).andExpect(status().isOk());

        assertThat(textOf(open(kind, id))).isEqualTo(before);
        assertThat(idsIn(showTrash(asha, null))).isEmpty();
        // Such as after a second click.
        restore(kind, id).andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource
    void nobodyCanBringBackWhatIsDeletedForever(TrashKind kind) throws Exception {
        String id = createAndDelete(kind);

        deleteForever(asha, kind, id).andExpect(status().isNoContent());

        assertThat(idsIn(showTrash(asha, null))).isEmpty();
        restore(kind, id).andExpect(status().isNotFound());
        open(kind, id).andExpect(status().isNotFound());
        deleteForever(asha, kind, id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TRASHED_ITEM_NOT_FOUND"));
    }

    @ParameterizedTest
    @EnumSource
    void aStrangerCannotSeeOrDeleteIt(TrashKind kind) throws Exception {
        TestUser ravi = users.createAndLogIn();
        String id = createAndDelete(kind);

        assertThat(idsIn(showTrash(ravi, null))).isEmpty();
        deleteForever(ravi, kind, id).andExpect(status().isNotFound());
        emptyTrash(ravi);

        restore(kind, id).andExpect(status().isOk());
    }

    /** The user must first put an item into the trash. So one wrong request can never lose it. */
    @ParameterizedTest
    @EnumSource
    void anItemOutsideTheTrashIsSafe(TrashKind kind) throws Exception {
        String id = create(kind);

        deleteForever(asha, kind, id).andExpect(status().isNotFound());
        emptyTrash(asha);

        open(kind, id).andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource
    void after30DaysItIsGoneForItsOwner(TrashKind kind) throws Exception {
        String id = createAndDelete(kind);

        changeDeletion(kind, id, "29 days 23 hours");
        assertThat(idsIn(showTrash(asha, null))).containsExactly(id);

        // The job that deletes it may run a little later.
        changeDeletion(kind, id, "30 days 1 minute");
        assertThat(idsIn(showTrash(asha, null))).isEmpty();
        restore(kind, id).andExpect(status().isNotFound());
        deleteForever(asha, kind, id).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @EnumSource
    void keepsAnItemThatTheOwnerRestoresAtTheSameMoment(TrashKind kind) throws Exception {
        String id = createAndDelete(kind);

        // The restore was faster, but it is not complete when the other request starts.
        CompletableFuture<Integer> deletion = transaction.execute(_ -> {
            jdbc.sql("UPDATE %s SET deleted_at = NULL WHERE id = ?".formatted(tableOf(kind)))
                    .param(UUID.fromString(id))
                    .update();

            CompletableFuture<Integer> started = CompletableFuture.supplyAsync(() -> statusOfDeleteForever(kind, id));
            await().until(this::someoneWaits);

            return started;
        });

        assertThat(deletion.join()).isEqualTo(404);
        open(kind, id).andExpect(status().isOk());
    }

    // The list

    @Test
    void showsAllKindsWithTheLastDeletedOneFirst() throws Exception {
        String note = createAndDelete(TrashKind.NOTE);
        String file = createAndDelete(TrashKind.FILE);
        String task = createAndDelete(TrashKind.TASK);
        String bookmark = createAndDelete(TrashKind.BOOKMARK);
        String collection = createAndDelete(TrashKind.COLLECTION);

        assertThat(idsIn(showTrash(asha, null))).containsExactly(collection, bookmark, task, file, note);
    }

    /** Many items can have the same time, because one request can delete them together. */
    @Test
    void showsEveryItemExactlyOnceOnAllPages() throws Exception {
        for (int i = 0; i < 15; i++) {
            insertDeletedNote("1 day");
            insertDeletedTask("1 day");
            insertDeletedTask(i + " hours");
        }

        var ids = new ArrayList<String>();
        var sizes = new ArrayList<Integer>();
        String cursor = null;

        do {
            String page = showTrash(asha, cursor);
            ids.addAll(idsIn(page));
            sizes.add(idsIn(page).size());
            cursor = JsonPath.read(page, "$.nextCursor");
        } while (cursor != null);

        assertThat(ids).hasSize(45).doesNotHaveDuplicates();
        assertThat(sizes).containsExactly(20, 20, 5);
    }

    @Test
    void theNextPageWorksAfterTheLastItemWasRestored() throws Exception {
        for (int i = 0; i < 21; i++) {
            insertDeletedTask(i + " hours");
        }

        String first = showTrash(asha, null);
        restore(TrashKind.TASK, idsIn(first).getLast()).andExpect(status().isOk());

        String second = showTrash(asha, JsonPath.read(first, "$.nextCursor"));
        assertThat(idsIn(second)).hasSize(1).doesNotContainAnyElementsOf(idsIn(first));
    }

    @ParameterizedTest
    @ValueSource(strings = {"goa", "_", "2026-12-28T10:00:00Z", "2026-12-28T10:00:00Z_goa", "goa_019b0000-0000"})
    void refusesAWrongCursor(String cursor) throws Exception {
        mvc.perform(get(TRASH).param("cursor", cursor).with(asha))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    // Names

    @Test
    void namesANoteWithoutATitleByItsFirstWords() throws Exception {
        String id = create("/api/v1/notes", """
                {"content": {"type": "doc", "content": [
                    {"type": "paragraph", "content": [{"type": "text", "text": "Pack  the bags"}]},
                    {"type": "paragraph", "content": [{"type": "text", "text": "and call a taxi"}]}
                ]}}
                """);
        deleteNormally(TrashKind.NOTE, id);

        assertThat(firstNameInTheTrash()).isEqualTo("Pack the bags and call a taxi");
    }

    @Test
    void anEmptyNoteHasNoName() throws Exception {
        deleteNormally(TrashKind.NOTE, create("/api/v1/notes", "{}"));

        assertThat(firstNameInTheTrash()).isNull();
    }

    @Test
    void namesABookmarkWithoutATitleByItsAddress() throws Exception {
        jdbc.sql("INSERT INTO bookmarks (account_id, url, deleted_at) VALUES (?, 'https://www.a.example/goa/', now())")
                .param(asha.id())
                .update();

        assertThat(firstNameInTheTrash()).isEqualTo("a.example/goa");
    }

    // Empty

    @Test
    void emptiesTheTrashOfAllKindsAndNothingElse() throws Exception {
        TestUser ravi = users.createAndLogIn();
        jdbc.sql("INSERT INTO tasks (account_id, title, deleted_at) VALUES (?, 'His task', now())")
                .param(ravi.id())
                .update();
        var safe = new ArrayList<String>();

        for (TrashKind kind : TrashKind.values()) {
            // In this order, because a user can have the name of a collection only once.
            createAndDelete(kind);
            safe.add(create(kind));
        }

        emptyTrash(asha);

        assertThat(idsIn(showTrash(asha, null))).isEmpty();
        assertThat(idsIn(showTrash(ravi, null))).hasSize(1);

        for (TrashKind kind : TrashKind.values()) {
            open(kind, safe.get(kind.ordinal())).andExpect(status().isOk());
        }
    }

    @Test
    void stopsAProgramThatDeletesTooOften() throws Exception {
        String id = createAndDelete(TrashKind.TASK);
        var limit = new RateLimit("trash-delete", 1800, Duration.ofHours(1));

        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }

        deleteForever(asha, TrashKind.TASK, id).andExpect(status().isTooManyRequests());
        mvc.perform(delete(TRASH).with(asha)).andExpect(status().isTooManyRequests());
        assertThat(idsIn(showTrash(asha, null))).containsExactly(id);
    }

    // Restore

    @Test
    void anItemGoesBackToItsFolderWithItsTags() throws Exception {
        String folder = create("/api/v1/bookmark-folders", "{\"name\": \"Trips\"}");
        String tag = create("/api/v1/tags", "{\"name\": \"goa\"}");
        String id = createBookmark("\"folderId\": \"%s\", \"tagIds\": [\"%s\"]".formatted(folder, tag));
        deleteNormally(TrashKind.BOOKMARK, id);

        restore(TrashKind.BOOKMARK, id)
                .andExpect(jsonPath("$.folderId").value(folder))
                .andExpect(jsonPath("$.tagIds[0]").value(tag));
    }

    @Test
    void anItemWithoutItsFolderComesBackToo() throws Exception {
        String folder = create("/api/v1/bookmark-folders", "{\"name\": \"Trips\"}");
        String id = createBookmark("\"folderId\": \"%s\"".formatted(folder));
        deleteNormally(TrashKind.BOOKMARK, id);
        mvc.perform(delete("/api/v1/bookmark-folders/" + folder).with(asha)).andExpect(status().isNoContent());

        restore(TrashKind.BOOKMARK, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.folderId").isEmpty());
    }

    // Requests

    private String showTrash(TestUser user, String cursor) throws Exception {
        var request = get(TRASH).with(user);

        if (cursor != null) {
            request.param("cursor", cursor);
        }

        return textOf(mvc.perform(request).andExpect(status().isOk()));
    }

    private ResultActions deleteForever(TestUser user, TrashKind kind, String id) throws Exception {
        return mvc.perform(delete(TRASH + "/{kind}/{id}", kind, id).with(user));
    }

    private int statusOfDeleteForever(TrashKind kind, String id) {
        try {
            return deleteForever(asha, kind, id).andReturn().getResponse().getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void emptyTrash(TestUser user) throws Exception {
        mvc.perform(delete(TRASH).with(user)).andExpect(status().isNoContent());
    }

    private ResultActions open(TrashKind kind, String id) throws Exception {
        return mvc.perform(get(addressOf(kind) + "/" + id).with(asha));
    }

    private void deleteNormally(TrashKind kind, String id) throws Exception {
        mvc.perform(delete(addressOf(kind) + "/" + id).with(asha)).andExpect(status().isNoContent());
    }

    private ResultActions restore(TrashKind kind, String id) throws Exception {
        return mvc.perform(post(addressOf(kind) + "/" + id + "/restore").with(asha));
    }

    private String createAndDelete(TrashKind kind) throws Exception {
        String id = create(kind);
        deleteNormally(kind, id);

        return id;
    }

    // Helpers

    private String firstNameInTheTrash() throws Exception {
        return JsonPath.read(showTrash(asha, null), "$.items[0].name");
    }

    private static List<String> idsIn(String page) {
        return JsonPath.read(page, "$.items[*].id");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }

    private void changeDeletion(TrashKind kind, String id, String ago) {
        jdbc.sql("UPDATE %s SET deleted_at = now() - CAST(? AS INTERVAL) WHERE id = ?".formatted(tableOf(kind)))
                .params(ago, UUID.fromString(id))
                .update();
    }

    private void insertDeletedNote(String ago) {
        jdbc.sql("""
                        INSERT INTO notes (id, account_id, content, text, deleted_at)
                        VALUES (uuidv4(), ?, '{}', '', date_trunc('day', now()) - CAST(? AS INTERVAL))
                        """).params(asha.id(), ago).update();
    }

    private void insertDeletedTask(String ago) {
        jdbc.sql("""
                        INSERT INTO tasks (id, account_id, title, deleted_at)
                        VALUES (uuidv4(), ?, 'Pack', date_trunc('day', now()) - CAST(? AS INTERVAL))
                        """).params(asha.id(), ago).update();
    }

    /** Says if somebody waits for the lock on a row. */
    private boolean someoneWaits() {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM pg_locks WHERE NOT granted)")
                .query(Boolean.class)
                .single();
    }

    // One item of each kind, with the name "Trip to Goa"

    private static String addressOf(TrashKind kind) {
        return "/api/v1/" + tableOf(kind);
    }

    /** The tables have the same names as the addresses. */
    private static String tableOf(TrashKind kind) {
        return switch (kind) {
            case NOTE -> "notes";
            case TASK -> "tasks";
            case BOOKMARK -> "bookmarks";
            case FILE -> "files";
            case COLLECTION -> "collections";
        };
    }

    private String create(TrashKind kind) throws Exception {
        return switch (kind) {
            case NOTE, TASK -> create(addressOf(kind), "{\"title\": \"Trip to Goa\"}");
            case BOOKMARK -> createBookmark("\"tagIds\": []");
            case FILE -> uploadFile();
            case COLLECTION -> create(addressOf(kind), "{\"name\": \"Trip to Goa\"}");
        };
    }

    /** With a title, so nobody opens the website. */
    private String createBookmark(String place) throws Exception {
        String url = "https://a.example/" + UUID.randomUUID();
        String body = "{\"url\": \"%s\", \"title\": \"Trip to Goa\", %s}".formatted(url, place);
        String answer = textOf(mvc.perform(json(post("/api/v1/bookmarks"), body).with(asha)));

        return JsonPath.read(answer, "$.bookmark.id");
    }

    private String uploadFile() throws Exception {
        var file = new MockMultipartFile("file", "Trip to Goa", "text/plain", new byte[] {1, 2, 3});

        return JsonPath.read(
                textOf(mvc.perform(multipart("/api/v1/files").file(file).with(asha))), "$.id");
    }

    private String create(String address, String body) throws Exception {
        return JsonPath.read(textOf(mvc.perform(json(post(address), body).with(asha))), "$.id");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
