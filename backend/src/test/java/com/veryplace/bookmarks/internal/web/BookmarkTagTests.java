package com.veryplace.bookmarks.internal.web;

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

/** The tags of a bookmark. {@code TagControllerTests} checks the tags themselves. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class BookmarkTagTests {

    private static final String BOOKMARKS = "/api/v1/bookmarks";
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
    void changesTheTagsOfABookmark() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String home = createTag("home");
        String bookmark = createBookmark(work, ideas);

        changeTags(bookmark, ideas, home)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));

        // Another change leaves them there.
        update(bookmark, "{\"title\": \"Buses\"}").andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));
        show(bookmark).andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));

        changeTags(bookmark).andExpect(jsonPath("$.tagIds", empty()));
        show(bookmark).andExpect(jsonPath("$.tagIds", empty()));
    }

    @Test
    void showsThebookmarksWithATag() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String both = createBookmark(work, ideas);
        createBookmark(ideas);
        createBookmark();

        mvc.perform(get(BOOKMARKS).param("tagId", work).with(asha))
                .andExpect(jsonPath("$.items[*].id", contains(both)))
                .andExpect(jsonPath("$.items[0].tagIds", containsInAnyOrder(work, ideas)));
    }

    @Test
    void leavesOutTagsThatAreGoneOrOfAnotherUser() throws Exception {
        String foreign = createTag("work");
        asha = users.createAndLogIn();
        String own = createTag("work");

        String bookmark = createBookmark(foreign, own, UUID.randomUUID().toString());
        show(bookmark).andExpect(jsonPath("$.tagIds", contains(own)));

        changeTags(bookmark, own, foreign).andExpect(status().isOk()).andExpect(jsonPath("$.tagIds", contains(own)));
        assertThat(bookmarksWith(foreign)).isZero();
    }

    @Test
    void hasALimit() throws Exception {
        String bookmark = createBookmark();
        String[] tooMany = Collections.nCopies(21, UUID.randomUUID().toString()).toArray(String[]::new);

        changeTags(bookmark, tooMany)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("tagIds"));
    }

    @Test
    void deletingATagKeepsTheBookmarks() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String bookmark = createBookmark(work, ideas);
        String deleted = createBookmark(work);
        mvc.perform(delete(BOOKMARKS + "/" + deleted).with(asha)).andExpect(status().isNoContent());

        mvc.perform(delete(TAGS + "/" + work).with(asha)).andExpect(status().isNoContent());

        show(bookmark).andExpect(status().isOk()).andExpect(jsonPath("$.tagIds", contains(ideas)));
        assertThat(bookmarksWith(work)).isZero();
    }

    @Test
    void aRestoredBookmarkHasItsTagsAgain() throws Exception {
        String work = createTag("work");
        String bookmark = createBookmark(work);
        mvc.perform(delete(BOOKMARKS + "/" + bookmark).with(asha)).andExpect(status().isNoContent());

        mvc.perform(post(BOOKMARKS + "/" + bookmark + "/restore").with(asha))
                .andExpect(jsonPath("$.tagIds", contains(work)));
    }

    /** Without the lock, a bookmark could get a tag that is deleted at the same moment. */
    @RepeatedTest(5)
    void neverKeepsATagThatIsGone() throws Exception {
        String work = createTag("work");
        String bookmark = createBookmark();

        CompletableFuture<Integer> change = inBackground(json(patch(BOOKMARKS + "/" + bookmark), tagsOf(work)));
        CompletableFuture<Integer> remove = inBackground(delete(TAGS + "/" + work));

        assertThat(change.join()).isEqualTo(200);
        assertThat(remove.join()).isEqualTo(204);
        assertThat(bookmarksWith(work)).isZero();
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

    private long bookmarksWith(String tagId) {
        return jdbc.sql("SELECT count(*) FROM bookmark_tags WHERE tag_id = ?")
                .param(UUID.fromString(tagId))
                .query(Long.class)
                .single();
    }

    private String createTag(String name) throws Exception {
        return idOf(mvc.perform(
                json(post(TAGS), "{\"name\": \"%s\"}".formatted(name)).with(asha)));
    }

    private String createBookmark(String... tagIds) throws Exception {
        // With a title, so nobody opens the website. Each one has another address, because a user has each only once.
        String body = """
                {"url": "https://a.example/%s", "title": "Trains", "tagIds": [%s]}
                """.formatted(UUID.randomUUID(), quoted(tagIds));
        String answer =
                textOf(mvc.perform(json(post(BOOKMARKS), body).with(asha)).andExpect(status().isOk()));

        return JsonPath.read(answer, "$.bookmark.id");
    }

    private ResultActions changeTags(String bookmarkId, String... tagIds) throws Exception {
        return update(bookmarkId, tagsOf(tagIds));
    }

    private ResultActions update(String bookmarkId, String body) throws Exception {
        return mvc.perform(json(patch(BOOKMARKS + "/" + bookmarkId), body).with(asha));
    }

    private ResultActions show(String bookmarkId) throws Exception {
        return mvc.perform(get(BOOKMARKS + "/" + bookmarkId).with(asha));
    }

    private static String tagsOf(String... tagIds) {
        return "{\"tagIds\": [%s]}".formatted(quoted(tagIds));
    }

    private static String quoted(String... tagIds) {
        return Arrays.stream(tagIds).map("\"%s\""::formatted).collect(Collectors.joining(", "));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(textOf(result.andExpect(status().isCreated())), "$.id");
    }

    private static String textOf(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
