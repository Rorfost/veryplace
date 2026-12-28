package com.veryplace.bookmarks.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import com.veryplace.bookmarks.internal.website.PageDetails;
import com.veryplace.bookmarks.internal.website.WebsiteVisitor;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** {@link com.veryplace.ownership.OwnershipTests} checks that nobody reaches a bookmark of another user. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class BookmarkControllerTests {

    private static final String ADDRESS = "/api/v1/bookmarks";
    private static final String URL = "https://trains.example/";
    private static final PageDetails DETAILS = new PageDetails("Trains", "Every train in Goa");

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    TestUsers users;

    /** No test opens a real website. */
    @MockitoBean
    WebsiteVisitor visitor;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    // Save

    @Test
    void savesAWebsite() throws Exception {
        String body = """
                {"url": " trains.example ", "title": " My\\ntrains ", "description": " For the trip\\nto Goa "}
                """;

        save(body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isNew").value(true))
                .andExpect(jsonPath("$.bookmark.url").value(URL))
                .andExpect(jsonPath("$.bookmark.title").value("My trains"))
                .andExpect(jsonPath("$.bookmark.description").value("For the trip\nto Goa"))
                .andExpect(jsonPath("$.bookmark.lookingUp").value(false))
                .andExpect(jsonPath("$.bookmark.createdAt").exists());

        // With an own title, nobody has to open the website.
        verify(visitor, never()).visit(any());
    }

    @ParameterizedTest
    @CsvSource({
        "HTTPS://Trains.Example, https://trains.example/",
        "http://trains.example?day=1, http://trains.example/?day=1",
        "trains.example/a b#top, https://trains.example/a%20b#top",
        "https://trains.example:8443/Goa, https://trains.example:8443/Goa",
        "https://पटरी.example/, https://xn--c2bvt8d.example/"
    })
    void writesTheAddressLikeABrowser(String typed, String saved) throws Exception {
        save("{\"url\": \"%s\", \"title\": \"Trains\"}".formatted(typed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookmark.url").value(saved));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "hello",
                "javascript:alert(1)",
                "data:text/html,hi",
                "file:///etc/passwd",
                "http://localhost:8080",
                "http://192.168.1.1/",
                "http://router.local/",
                "https://asha:secret@trains.example/"
            })
    void refusesWhatIsNoPublicWebsite(String url) throws Exception {
        save("{\"url\": \"%s\"}".formatted(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_BOOKMARK_ADDRESS"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"url\": null}", "{\"url\": \"  \"}"})
    void needsAnAddress(String body) throws Exception {
        save(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("url"));
    }

    @Test
    void refusesWhatIsTooLong() throws Exception {
        save("{\"url\": \"%s\"}".formatted(URL + "a".repeat(2049 - URL.length())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOKMARK_ADDRESS_TOO_LONG"));
        save("{\"url\": \"%s\", \"title\": \"%s\"}".formatted(URL, "a".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));
        save("{\"url\": \"%s\", \"title\": \"a\", \"description\": \"%s\"}".formatted(URL, "a".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"));
    }

    // Every website only once

    @Test
    void savingTheSameWebsiteAgainChangesNothing() throws Exception {
        String id = saveWithTitle(URL, "Trains");

        save("{\"url\": \"trains.example\", \"title\": \"Other\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isNew").value(false))
                .andExpect(jsonPath("$.bookmark.id").value(id))
                .andExpect(jsonPath("$.bookmark.title").value("Trains"));

        list("").andExpect(jsonPath("$.items[*].id", contains(id)));
    }

    /** The user chose the folder of the old one on purpose. */
    @Test
    void savingTheSameWebsiteAgainKeepsItsFolderAndTags() throws Exception {
        String id = saveWithTitle(URL, "Trains");
        String folder = JsonPath.read(
                textOf(mvc.perform(json(post("/api/v1/bookmark-folders"), "{\"name\": \"Trips\"}")
                        .with(asha))),
                "$.id");
        String tag = JsonPath.read(
                textOf(mvc.perform(
                        json(post("/api/v1/tags"), "{\"name\": \"goa\"}").with(asha))),
                "$.id");

        save("{\"url\": \"%s\", \"folderId\": \"%s\", \"tagIds\": [\"%s\"]}".formatted(URL, folder, tag))
                .andExpect(jsonPath("$.isNew").value(false));

        show(id).andExpect(jsonPath("$.folderId").value(nullValue())).andExpect(jsonPath("$.tagIds", empty()));
    }

    @Test
    void twoRequestsAtTheSameMomentSaveOnlyOne() throws Exception {
        for (int i = 0; i < 10; i++) {
            String body = "{\"url\": \"%s\", \"title\": \"Trains\"}".formatted(URL + i);

            var first = inBackground(json(post(ADDRESS), body));
            var second = inBackground(json(post(ADDRESS), body));

            assertThat(List.of(first.join(), second.join())).containsOnly(200);
        }

        assertThat(JsonPath.<List<String>>read(textOf(list("")), "$.items[*].id"))
                .hasSize(10);
    }

    @Test
    void anotherUserCanHaveTheSameWebsite() throws Exception {
        saveWithTitle(URL, "Trains");
        TestUser ravi = users.createAndLogIn();

        mvc.perform(json(post(ADDRESS), "{\"url\": \"%s\", \"title\": \"Mine\"}".formatted(URL))
                        .with(ravi))
                .andExpect(jsonPath("$.isNew").value(true))
                .andExpect(jsonPath("$.bookmark.title").value("Mine"));
    }

    // The title from the website

    @Test
    void fillsInTheTitleOfTheWebsiteALittleLater() throws Exception {
        var website = new CompletableFuture<Optional<PageDetails>>();
        given(visitor.visit(URL)).willAnswer(_ -> website.join());

        // The website did not answer yet, and nobody waits for it.
        String id = idOf(save("{\"url\": \"%s\"}".formatted(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookmark.title").value(nullValue()))
                .andExpect(jsonPath("$.bookmark.lookingUp").value(true)));
        show(id).andExpect(jsonPath("$.lookingUp").value(true));

        website.complete(Optional.of(DETAILS));
        waitForTheWebsite(id);

        show(id).andExpect(jsonPath("$.title").value("Trains"))
                .andExpect(jsonPath("$.description").value("Every train in Goa"));
    }

    @Test
    void staysWithoutATitleWhenTheWebsiteHasNone() throws Exception {
        given(visitor.visit(any())).willReturn(Optional.empty());

        String id = idOf(save("{\"url\": \"%s\"}".formatted(URL)));
        waitForTheWebsite(id);

        show(id).andExpect(jsonPath("$.title").value(nullValue()))
                .andExpect(jsonPath("$.description").value(nullValue()));
    }

    @Test
    void neverReplacesTheWordsOfTheUser() throws Exception {
        var website = new CompletableFuture<Optional<PageDetails>>();
        given(visitor.visit(URL)).willAnswer(_ -> website.join());

        String id = idOf(save("{\"url\": \"%s\", \"description\": \"For the trip\"}".formatted(URL)));
        update(id, "{\"title\": \"My trains\"}").andExpect(status().isOk());

        website.complete(Optional.of(DETAILS));
        waitForTheWebsite(id);

        show(id).andExpect(jsonPath("$.title").value("My trains"))
                .andExpect(jsonPath("$.description").value("For the trip"));
    }

    @Test
    void forgetsTheAnswerOfAnOldAddress() throws Exception {
        String other = "https://buses.example/";
        var trains = new CompletableFuture<Optional<PageDetails>>();
        given(visitor.visit(URL)).willAnswer(_ -> trains.join());
        given(visitor.visit(other)).willReturn(Optional.of(new PageDetails("Buses", null)));

        String id = idOf(save("{\"url\": \"%s\"}".formatted(URL)));
        update(id, "{\"url\": \"%s\"}".formatted(other))
                .andExpect(jsonPath("$.lookingUp").value(true));
        waitForTheWebsite(id);

        trains.complete(Optional.of(DETAILS));

        // The next visit starts after the late answer, so it is done too.
        waitForTheWebsite(idOf(save("{\"url\": \"%s\"}".formatted(other + "goa"))));
        show(id).andExpect(jsonPath("$.title").value("Buses"))
                .andExpect(jsonPath("$.description").value(nullValue()));
    }

    @Test
    void asksAgainWhenTheUserRemovesTheTitle() throws Exception {
        given(visitor.visit(URL)).willReturn(Optional.of(DETAILS));
        String id = saveWithTitle(URL, "My trains");

        update(id, "{\"title\": \"  \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(nullValue()))
                .andExpect(jsonPath("$.lookingUp").value(true));
        waitForTheWebsite(id);

        show(id).andExpect(jsonPath("$.title").value("Trains"));
    }

    @Test
    void onlyANewAddressOrTitleStartsAVisit() throws Exception {
        String id = idOf(save("{\"url\": \"%s\"}".formatted(URL)));
        waitForTheWebsite(id);

        update(id, "{\"description\": \"For the trip\"}")
                .andExpect(jsonPath("$.lookingUp").value(false));
        verify(visitor).visit(URL);
    }

    /** Otherwise the page would ask again and again. */
    @Test
    void stopsWaitingAfterOneMinute() throws Exception {
        String id = saveWithTitle(URL, "Trains");

        jdbc.sql("UPDATE bookmarks SET looking_up_since = now() - INTERVAL '61 seconds' WHERE id = ?")
                .param(UUID.fromString(id))
                .update();

        show(id).andExpect(jsonPath("$.lookingUp").value(false));
    }

    // List

    @Test
    void showsAnEmptyList() throws Exception {
        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void showsTheNewestFirst() throws Exception {
        String first = saveWithTitle("https://a.example", "A");
        String second = saveWithTitle("https://b.example", "B");
        update(first, "{\"title\": \"Changed\"}");

        list("").andExpect(jsonPath("$.items[*].id", contains(second, first)));
    }

    @Test
    void showsEveryBookmarkExactlyOnceOnThePages() throws Exception {
        var ids = new ArrayList<String>();

        for (int i = 0; i < 105; i++) {
            ids.add(insertBookmark(i));
        }

        String first = textOf(list(""));
        String second = textOf(list("?cursor=" + JsonPath.read(first, "$.nextCursor")));
        String third = textOf(list("?cursor=" + JsonPath.read(second, "$.nextCursor")));

        var shown = new ArrayList<String>();
        List.of(first, second, third).forEach(page -> shown.addAll(JsonPath.read(page, "$.items[*].id")));

        assertThat(shown).containsExactlyInAnyOrderElementsOf(ids);
        assertThat(JsonPath.<Object>read(third, "$.nextCursor")).isNull();
    }

    @Test
    void theBookmarkOfAnotherUserIsNoCursor() throws Exception {
        String id = saveWithTitle(URL, "Trains");
        TestUser ravi = users.createAndLogIn();
        mvc.perform(json(post(ADDRESS), "{\"url\": \"%s\", \"title\": \"Mine\"}".formatted(URL))
                        .with(ravi))
                .andExpect(status().isOk());

        mvc.perform(get(ADDRESS + "?cursor=" + id).with(ravi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()));
    }

    // Change

    @Test
    void changesOnlyWhatTheRequestHas() throws Exception {
        String id = saveWithTitle(URL, "Trains");

        update(id, "{\"description\": \"For the trip\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Trains"))
                .andExpect(jsonPath("$.description").value("For the trip"));
        update(id, "{\"url\": \"buses.example\"}")
                .andExpect(jsonPath("$.url").value("https://buses.example/"))
                .andExpect(jsonPath("$.title").value("Trains"));
        update(id, "{\"description\": null}")
                .andExpect(jsonPath("$.title").value("Trains"))
                .andExpect(jsonPath("$.description").value(nullValue()));

        verify(visitor, never()).visit(any());
    }

    @Test
    void refusesAWrongChange() throws Exception {
        String id = saveWithTitle(URL, "Trains");

        update(id, "{\"url\": \"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("url"));
        update(id, "{\"url\": \"http://localhost\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_BOOKMARK_ADDRESS"));
        update(id, "{\"title\": \"%s\"}".formatted("a".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));

        show(id).andExpect(jsonPath("$.url").value(URL))
                .andExpect(jsonPath("$.title").value("Trains"));
    }

    @Test
    void cannotChangeToAWebsiteThatIsThereAlready() throws Exception {
        saveWithTitle(URL, "Trains");
        String id = saveWithTitle("https://buses.example", "Buses");

        update(id, "{\"url\": \"trains.example\", \"title\": \"Trains\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKMARK_EXISTS"));

        show(id).andExpect(jsonPath("$.url").value("https://buses.example/"))
                .andExpect(jsonPath("$.title").value("Buses"));
    }

    // Trash

    @Test
    void aDeletedBookmarkIsGoneUntilItsOwnerRestoresIt() throws Exception {
        String id = saveWithTitle(URL, "Trains");
        String other = saveWithTitle("https://buses.example", "Buses");

        remove(id).andExpect(status().isNoContent());

        assertGone(show(id));
        assertGone(update(id, "{\"title\": \"Goa\"}"));
        assertGone(remove(id));
        list("").andExpect(jsonPath("$.items[*].id", contains(other)));

        restore(id).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Trains"));
        restore(id).andExpect(status().isOk());
        list("").andExpect(jsonPath("$.items[*].id", contains(other, id)));
    }

    @Test
    void cannotRestoreAWebsiteThatTheUserSavedAgain() throws Exception {
        String old = saveWithTitle(URL, "Trains");
        remove(old);
        String id = saveWithTitle(URL, "Trains again");

        restore(old)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKMARK_EXISTS"));

        list("").andExpect(jsonPath("$.items[*].id", contains(id)));
    }

    /** From then on, the job may delete the bookmark at any moment. */
    @Test
    void nobodyRestoresABookmarkAfter30Days() throws Exception {
        String id = saveWithTitle(URL, "Trains");
        jdbc.sql("UPDATE bookmarks SET deleted_at = now() - INTERVAL '30 days 1 minute' WHERE id = ?")
                .param(UUID.fromString(id))
                .update();

        assertGone(restore(id));
    }

    /** A change must not bring the bookmark back, and also not the late answer of the website. */
    @Test
    void nothingBringsADeletedBookmarkBack() throws Exception {
        for (int i = 0; i < 20; i++) {
            String id = idOf(save("{\"url\": \"%s\"}".formatted(URL + i)));

            var changing = inBackground(json(patch(ADDRESS + "/" + id), "{\"title\": \"Goa\"}"));
            var deleting = inBackground(delete(ADDRESS + "/" + id));

            assertThat(changing.join()).isIn(200, 404);
            assertThat(deleting.join()).isEqualTo(204);
            assertGone(show(id));
        }
    }

    // Limits

    @Test
    void stopsAProgramThatSavesTooManyBookmarks() throws Exception {
        useUp(new RateLimit("bookmark-new", 300, Duration.ofHours(1)));

        save("{\"url\": \"%s\"}".formatted(URL))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void stopsAProgramThatChangesTooMuch() throws Exception {
        String id = saveWithTitle(URL, "Trains");
        useUp(new RateLimit("bookmark-change", 1800, Duration.ofHours(1)));

        update(id, "{\"title\": \"Goa\"}").andExpect(status().isTooManyRequests());
        restore(id).andExpect(status().isTooManyRequests());

        // Reading and deleting always work.
        show(id).andExpect(status().isOk());
        remove(id).andExpect(status().isNoContent());
    }

    @Test
    void opensNoWebsiteAfterTooManyVisits() throws Exception {
        useUp(new RateLimit("bookmark-visit", 300, Duration.ofHours(1)));

        String id = idOf(save("{\"url\": \"%s\"}".formatted(URL)).andExpect(status().isOk()));
        waitForTheWebsite(id);

        verify(visitor, never()).visit(any());
    }

    // Helpers

    private void waitForTheWebsite(String id) {
        await().until(() -> !JsonPath.<Boolean>read(textOf(show(id)), "$.lookingUp"));
    }

    private void useUp(RateLimit limit) {
        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }
    }

    private static void assertGone(ResultActions answer) throws Exception {
        answer.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKMARK_NOT_FOUND"));
    }

    private String saveWithTitle(String url, String title) throws Exception {
        return idOf(save("{\"url\": \"%s\", \"title\": \"%s\"}".formatted(url, title))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isNew").value(true)));
    }

    /** Faster than a request. All of them have exactly the same time. */
    private String insertBookmark(int number) {
        return jdbc.sql("""
                        INSERT INTO bookmarks (account_id, url, created_at)
                        VALUES (:accountId, 'https://a.example/' || :number, date_trunc('day', now())) RETURNING id
                        """)
                .param("accountId", asha.id())
                .param("number", number)
                .query(String.class)
                .single();
    }

    private ResultActions save(String body) throws Exception {
        return mvc.perform(json(post(ADDRESS), body).with(asha));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(ADDRESS + query).with(asha));
    }

    private ResultActions show(String id) throws Exception {
        return mvc.perform(get(ADDRESS + "/" + id).with(asha));
    }

    private ResultActions update(String id, String body) throws Exception {
        return mvc.perform(json(patch(ADDRESS + "/" + id), body).with(asha));
    }

    private ResultActions remove(String id) throws Exception {
        return mvc.perform(delete(ADDRESS + "/" + id).with(asha));
    }

    private ResultActions restore(String id) throws Exception {
        return mvc.perform(post(ADDRESS + "/" + id + "/restore").with(asha));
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

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String idOf(ResultActions answer) throws Exception {
        return JsonPath.read(textOf(answer), "$.bookmark.id");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
