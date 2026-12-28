package com.veryplace.notes.internal.web;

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
import com.veryplace.notes.internal.service.NoteFolderService;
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
class NoteFolderControllerTests {

    private static final String FOLDERS = "/api/v1/note-folders";
    private static final String NOTES = "/api/v1/notes";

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
        createNote(work);
        createNote(work);
        moveToTrash(createNote(work));

        rename(trips, "Zoo")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Zoo"));

        showFolders()
                .andExpect(jsonPath("$.items[*].name", contains("work plans", "Zoo")))
                .andExpect(jsonPath("$.items[*].notes", contains(2, 0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Trips", "TRIPS", " trips "})
    void refusesANameThatExists(String name) throws Exception {
        createFolder("Trips");
        String work = createFolder("Work");

        create(name)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOTE_FOLDER_NAME_TAKEN"));
        rename(work, name)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOTE_FOLDER_NAME_TAKEN"));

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
        jdbc.sql("INSERT INTO note_folders (account_id, name) SELECT ?, 'Folder ' || n FROM generate_series(1, ?) n")
                .params(asha.id(), NoteFolderService.MAX_FOLDERS)
                .update();

        create("One more")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_NOTE_FOLDERS"));
    }

    // Notes in folders

    @Test
    void showsTheNotesInAFolder() throws Exception {
        String trips = createFolder("Trips");
        String goa = createNote(trips);
        createNote(null);

        mvc.perform(get(NOTES).param("folderId", trips).with(asha))
                .andExpect(jsonPath("$.items[*].id", contains(goa)))
                .andExpect(jsonPath("$.items[0].folderId").value(trips));
        mvc.perform(get(NOTES).param("folderId", UUID.randomUUID().toString()).with(asha))
                .andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void movesANote() throws Exception {
        String trips = createFolder("Trips");
        String note = createNote(null);

        update(note, "{\"folderId\": \"%s\"}".formatted(trips))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.folderId").value(trips))
                .andExpect(jsonPath("$.version").value(1));

        // Another change leaves it there.
        update(note, "{\"pinned\": true}").andExpect(jsonPath("$.folderId").value(trips));
        update(note, "{\"folderId\": null}")
                .andExpect(jsonPath("$.folderId").value(nullValue()))
                .andExpect(jsonPath("$.pinned").value(true));
    }

    @Test
    void neverPutsANoteIntoAFolderOfAnotherUser() throws Exception {
        String foreign = createFolder("Trips");
        asha = users.createAndLogIn();
        String note = createNote(null);

        update(note, "{\"folderId\": \"%s\"}".formatted(foreign))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOTE_FOLDER_NOT_FOUND"));

        // A new note is more important than its place, so it is saved.
        assertThat(folderOf(createNote(foreign))).isNull();
    }

    @Test
    void deletingAFolderKeepsItsNotes() throws Exception {
        String trips = createFolder("Trips");
        String note = createNote(trips);
        String deleted = createNote(trips);
        moveToTrash(deleted);

        mvc.perform(delete(FOLDERS + "/" + trips).with(asha)).andExpect(status().isNoContent());

        assertThat(folderOf(note)).isNull();
        mvc.perform(post(NOTES + "/" + deleted + "/restore").with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.folderId").value(nullValue()));
        create("Trips").andExpect(status().isCreated());
    }

    @Test
    void aRestoredNoteGoesBackToItsFolder() throws Exception {
        String trips = createFolder("Trips");
        String note = createNote(trips);
        moveToTrash(note);

        mvc.perform(post(NOTES + "/" + note + "/restore").with(asha))
                .andExpect(jsonPath("$.folderId").value(trips));
    }

    /** Without the right order of locks, the two changes would wait for each other, or one would fail. */
    @RepeatedTest(5)
    void movingANoteAndDeletingTheFolderAtTheSameTimeWorks() throws Exception {
        String trips = createFolder("Trips");
        String note = createNote(trips);
        String body = "{\"folderId\": \"%s\"}".formatted(trips);

        CompletableFuture<Integer> move = inBackground(json(patch(NOTES + "/" + note), body));
        CompletableFuture<Integer> remove = inBackground(delete(FOLDERS + "/" + trips));

        assertThat(move.join()).isIn(200, 404);
        assertThat(remove.join()).isEqualTo(204);
        assertThat(folderOf(note)).isNull();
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

    private String createNote(String folderId) throws Exception {
        String body = folderId == null ? "{}" : "{\"folderId\": \"%s\"}".formatted(folderId);

        return idOf(mvc.perform(json(post(NOTES), body).with(asha)).andExpect(status().isCreated()));
    }

    private ResultActions update(String noteId, String body) throws Exception {
        return mvc.perform(json(patch(NOTES + "/" + noteId), body).with(asha));
    }

    private void moveToTrash(String noteId) throws Exception {
        mvc.perform(delete(NOTES + "/" + noteId).with(asha)).andExpect(status().isNoContent());
    }

    private UUID folderOf(String noteId) {
        return jdbc.sql("SELECT folder_id FROM notes WHERE id = ?")
                .param(UUID.fromString(noteId))
                .query((row, number) -> row.getObject("folder_id", UUID.class))
                .list()
                .getFirst();
    }

    private static String nameOf(String name) {
        return "{\"name\": \"%s\"}".formatted(name.replace("\n", "\\n"));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
