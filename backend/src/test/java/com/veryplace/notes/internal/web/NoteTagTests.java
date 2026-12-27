package com.veryplace.notes.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The tags of a note. {@code TagControllerTests} checks the tags themselves. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class NoteTagTests {

    private static final String NOTES = "/api/v1/notes";
    private static final String TAGS = "/api/v1/tags";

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

    @Test
    void changesTheTagsOfANote() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String home = createTag("home");
        String note = createNote(work, ideas);

        changeTags(note, ideas, home)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)))
                .andExpect(jsonPath("$.version").value(1));

        // Another change leaves them there.
        update(note, "{\"pinned\": true}").andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));
        show(note).andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));

        changeTags(note).andExpect(jsonPath("$.tagIds", empty()));
        show(note).andExpect(jsonPath("$.tagIds", empty()));
    }

    @Test
    void showsTheNotesWithATag() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String both = createNote(work, ideas);
        createNote(ideas);
        createNote();

        mvc.perform(get(NOTES).param("tagId", work).with(asha))
                .andExpect(jsonPath("$.items[*].id", contains(both)))
                .andExpect(jsonPath("$.items[0].tagIds", containsInAnyOrder(work, ideas)));
    }

    @Test
    void leavesOutTagsThatAreGoneOrOfAnotherUser() throws Exception {
        String foreign = createTag("work");
        asha = users.createAndLogIn();
        String own = createTag("work");

        String note = createNote(foreign, own, UUID.randomUUID().toString());
        show(note).andExpect(jsonPath("$.tagIds", contains(own)));

        changeTags(note, own, foreign).andExpect(status().isOk()).andExpect(jsonPath("$.tagIds", contains(own)));
        assertThat(notesWith(foreign)).isZero();
    }

    @Test
    void hasALimit() throws Exception {
        String note = createNote();
        String[] tooMany = Collections.nCopies(21, UUID.randomUUID().toString()).toArray(String[]::new);

        changeTags(note, tooMany)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("tagIds"));
    }

    @Test
    void deletingATagKeepsTheNotes() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String note = createNote(work, ideas);
        String deleted = createNote(work);
        mvc.perform(delete(NOTES + "/" + deleted).with(asha)).andExpect(status().isNoContent());

        mvc.perform(delete(TAGS + "/" + work).with(asha)).andExpect(status().isNoContent());

        show(note).andExpect(status().isOk()).andExpect(jsonPath("$.tagIds", contains(ideas)));
        assertThat(notesWith(work)).isZero();
    }

    @Test
    void aRestoredNoteHasItsTagsAgain() throws Exception {
        String work = createTag("work");
        String note = createNote(work);
        mvc.perform(delete(NOTES + "/" + note).with(asha)).andExpect(status().isNoContent());

        mvc.perform(post(NOTES + "/" + note + "/restore").with(asha)).andExpect(jsonPath("$.tagIds", contains(work)));
    }

    /** Without the lock, a note could get a tag that is deleted at the same moment. */
    @RepeatedTest(5)
    void neverKeepsATagThatIsGone() throws Exception {
        String work = createTag("work");
        String note = createNote();

        CompletableFuture<Integer> change = inBackground(json(patch(NOTES + "/" + note), tagsOf(work)));
        CompletableFuture<Integer> remove = inBackground(delete(TAGS + "/" + work));

        assertThat(change.join()).isEqualTo(200);
        assertThat(remove.join()).isEqualTo(204);
        assertThat(notesWith(work)).isZero();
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

    private long notesWith(String tagId) {
        return jdbc.sql("SELECT count(*) FROM note_tags WHERE tag_id = ?")
                .param(UUID.fromString(tagId))
                .query(Long.class)
                .single();
    }

    private String createTag(String name) throws Exception {
        return idOf(mvc.perform(
                json(post(TAGS), "{\"name\": \"%s\"}".formatted(name)).with(asha)));
    }

    private String createNote(String... tagIds) throws Exception {
        return idOf(mvc.perform(json(post(NOTES), tagsOf(tagIds)).with(asha)));
    }

    private ResultActions changeTags(String noteId, String... tagIds) throws Exception {
        return update(noteId, tagsOf(tagIds));
    }

    private ResultActions update(String noteId, String body) throws Exception {
        return mvc.perform(json(patch(NOTES + "/" + noteId), body).with(asha));
    }

    private ResultActions show(String noteId) throws Exception {
        return mvc.perform(get(NOTES + "/" + noteId).with(asha));
    }

    private static String tagsOf(String... tagIds) {
        return "{\"tagIds\": [%s]}"
                .formatted(Arrays.stream(tagIds).map("\"%s\""::formatted).collect(Collectors.joining(", ")));
    }

    private static String idOf(ResultActions result) throws Exception {
        String answer =
                result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        return JsonPath.read(answer, "$.id");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
