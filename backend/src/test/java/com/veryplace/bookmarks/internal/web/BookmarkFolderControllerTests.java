package com.veryplace.bookmarks.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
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
import com.veryplace.bookmarks.internal.service.BookmarkFolderService;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** {@link com.veryplace.ownership.OwnershipTests} checks that nobody reaches a folder of another user. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class BookmarkFolderControllerTests {

    private static final String FOLDERS = "/api/v1/bookmark-folders";
    private static final String BOOKMARKS = "/api/v1/bookmarks";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    // Folders

    @Test
    void createsRenamesAndShowsFolders() throws Exception {
        String work = createFolder(" work\n plans ");
        String trips = createFolder("Trips");
        createBookmark(work);
        createBookmark(work);
        moveToTrash(createBookmark(work));

        rename(trips, "Zoo")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Zoo"));

        showFolders()
                .andExpect(jsonPath("$.items[*].name", contains("work plans", "Zoo")))
                .andExpect(jsonPath("$.items[*].bookmarks", contains(2, 0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Trips", "TRIPS", " trips "})
    void refusesANameThatExists(String name) throws Exception {
        createFolder("Trips");
        String work = createFolder("Work");

        create(name)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKMARK_FOLDER_NAME_TAKEN"));
        rename(work, name)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKMARK_FOLDER_NAME_TAKEN"));

        showFolders().andExpect(jsonPath("$.items[*].name", contains("Trips", "Work")));
    }

    @Test
    void canChangeTheCapitalLettersOfItsOwnName() throws Exception {
        rename(createFolder("trips"), "Trips").andExpect(status().isOk());
    }

    @Test
    void twoUsersCanHaveTheSameName() throws Exception {
        createFolder("Trips");
        asha = users.createAndLogIn();

        create("Trips").andExpect(status().isCreated());
        showFolders().andExpect(jsonPath("$.items[*].name", contains("Trips")));
    }

    @Test
    void refusesANameThatIsEmptyOrTooLong() throws Exception {
        create("  ").andExpect(status().isBadRequest());
        create("a".repeat(61))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
        create("a".repeat(60)).andExpect(status().isCreated());
    }

    @Test
    void hasALimit() throws Exception {
        jdbc.sql(
                        "INSERT INTO bookmark_folders (account_id, name) SELECT ?, 'Folder ' || n FROM generate_series(1, ?) n")
                .params(asha.id(), BookmarkFolderService.MAX_FOLDERS)
                .update();

        create("One more")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_BOOKMARK_FOLDERS"));
    }

    // Bookmarks in folders

    @Test
    void showsTheBookmarksInAFolder() throws Exception {
        String trips = createFolder("Trips");
        String goa = createBookmark(trips);
        createBookmark(null);

        mvc.perform(get(BOOKMARKS).param("folderId", trips).with(asha))
                .andExpect(jsonPath("$.items[*].id", contains(goa)))
                .andExpect(jsonPath("$.items[0].folderId").value(trips));
        mvc.perform(get(BOOKMARKS)
                        .param("folderId", UUID.randomUUID().toString())
                        .with(asha))
                .andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void movesABookmark() throws Exception {
        String trips = createFolder("Trips");
        String bookmark = createBookmark(null);

        update(bookmark, "{\"folderId\": \"%s\"}".formatted(trips))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.folderId").value(trips));

        // Another change leaves it there.
        update(bookmark, "{\"title\": \"Buses\"}")
                .andExpect(jsonPath("$.folderId").value(trips));
        update(bookmark, "{\"folderId\": null}")
                .andExpect(jsonPath("$.folderId").value(nullValue()))
                .andExpect(jsonPath("$.title").value("Buses"));
    }

    @Test
    void neverPutsABookmarkIntoAFolderOfAnotherUser() throws Exception {
        String foreign = createFolder("Trips");
        asha = users.createAndLogIn();
        String bookmark = createBookmark(null);

        update(bookmark, "{\"folderId\": \"%s\"}".formatted(foreign))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOOKMARK_FOLDER_NOT_FOUND"));

        // A new bookmark is more important than its place, so it is saved.
        assertThat(folderOf(createBookmark(foreign))).isNull();
    }

    @Test
    void deletingAFolderKeepsItsBookmarks() throws Exception {
        String trips = createFolder("Trips");
        String bookmark = createBookmark(trips);
        String deleted = createBookmark(trips);
        moveToTrash(deleted);

        mvc.perform(delete(FOLDERS + "/" + trips).with(asha)).andExpect(status().isNoContent());

        assertThat(folderOf(bookmark)).isNull();
        mvc.perform(post(BOOKMARKS + "/" + deleted + "/restore").with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.folderId").value(nullValue()));
        create("Trips").andExpect(status().isCreated());
    }

    @Test
    void aRestoredBookmarkGoesBackToItsFolder() throws Exception {
        String trips = createFolder("Trips");
        String bookmark = createBookmark(trips);
        moveToTrash(bookmark);

        mvc.perform(post(BOOKMARKS + "/" + bookmark + "/restore").with(asha))
                .andExpect(jsonPath("$.folderId").value(trips));
    }

    /** Without the right order of locks, the two changes would wait for each other, or one would fail. */
    @RepeatedTest(5)
    void movingABookmarkAndDeletingTheFolderAtTheSameTimeWorks() throws Exception {
        String trips = createFolder("Trips");
        String bookmark = createBookmark(trips);
        String body = "{\"folderId\": \"%s\"}".formatted(trips);

        CompletableFuture<Integer> move = inBackground(json(patch(BOOKMARKS + "/" + bookmark), body));
        CompletableFuture<Integer> remove = inBackground(delete(FOLDERS + "/" + trips));

        assertThat(move.join()).isIn(200, 404);
        assertThat(remove.join()).isEqualTo(204);
        assertThat(folderOf(bookmark)).isNull();
    }

    private CompletableFuture<Integer> inBackground(MockHttpServletRequestBuilder request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return mvc.perform(request.with(asha)).andReturn().getResponse().getStatus();
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        });
    }

    private String createFolder(String name) throws Exception {
        return idOf(create(name).andExpect(status().isCreated()));
    }

    private ResultActions create(String name) throws Exception {
        return mvc.perform(json(post(FOLDERS), nameOf(name)).with(asha));
    }

    private ResultActions rename(String folderId, String name) throws Exception {
        return mvc.perform(json(patch(FOLDERS + "/" + folderId), nameOf(name)).with(asha));
    }

    private ResultActions showFolders() throws Exception {
        return mvc.perform(get(FOLDERS).with(asha)).andExpect(status().isOk());
    }

    private String createBookmark(String folderId) throws Exception {
        // With a title, so nobody opens the website. Each one has another address, because a user has each only once.
        String body = """
                {"url": "https://a.example/%s", "title": "Trains", "folderId": %s}
                """.formatted(UUID.randomUUID(), folderId == null ? null : "\"" + folderId + "\"");
        String answer =
                textOf(mvc.perform(json(post(BOOKMARKS), body).with(asha)).andExpect(status().isOk()));

        return JsonPath.read(answer, "$.bookmark.id");
    }

    private ResultActions update(String bookmarkId, String body) throws Exception {
        return mvc.perform(json(patch(BOOKMARKS + "/" + bookmarkId), body).with(asha));
    }

    private void moveToTrash(String bookmarkId) throws Exception {
        mvc.perform(delete(BOOKMARKS + "/" + bookmarkId).with(asha)).andExpect(status().isNoContent());
    }

    private UUID folderOf(String bookmarkId) {
        return jdbc.sql("SELECT folder_id FROM bookmarks WHERE id = ?")
                .param(UUID.fromString(bookmarkId))
                .query((row, number) -> row.getObject("folder_id", UUID.class))
                .list()
                .getFirst();
    }

    private static String nameOf(String name) {
        return "{\"name\": \"%s\"}".formatted(name.replace("\n", "\\n"));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(textOf(result), "$.id");
    }

    private static String textOf(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
