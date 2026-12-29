package com.veryplace.notes.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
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

/** From making a link to a note until a visitor reads it. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class NoteShareTests {

    // A new network for each test, because the limits really save their numbers.
    private final String visitor = AccountTestConfiguration.newAddress();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    SharingService sharing;

    @Autowired
    RateLimiter rateLimiter;

    TestUser raj;
    String noteId;

    @BeforeEach
    void writeANote() throws Exception {
        raj = users.createAndLogIn();
        noteId = create("Trip to Goa", "Meet at 9");
    }

    // The owner

    @Test
    void sharesANote() throws Exception {
        share("{}")
                .andExpect(status().isCreated())
                // 22 characters, so nobody can guess it.
                .andExpect(jsonPath("$.url", matchesPattern("http://localhost:3000/s/[a-z0-9]{22}")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.name", nullValue()))
                .andExpect(jsonPath("$.hasPassword").value(false))
                .andExpect(jsonPath("$.openCount").value(0));
    }

    @Test
    void theNoteAndTheListShowThatItIsShared() throws Exception {
        String privateNote = create("Private", "Only for me");
        String url = urlOf(share("{\"maxOpens\": 3}"));

        showNote()
                .andExpect(jsonPath("$.share.url").value(url))
                .andExpect(jsonPath("$.share.maxOpens").value(3));
        mvc.perform(get("/api/v1/notes/" + privateNote).with(raj)).andExpect(jsonPath("$.share", nullValue()));

        for (String search : List.of("", "?search=goa")) {
            mvc.perform(get("/api/v1/notes" + search).with(raj))
                    .andExpect(jsonPath("$.items[?(@.id == '%s')].isShared", noteId)
                            .value(true));
        }

        mvc.perform(get("/api/v1/notes").with(raj))
                .andExpect(jsonPath("$.items[?(@.id == '%s')].isShared", privateNote)
                        .value(false));
    }

    /** The sign in the list is a warning that others can read the note. */
    @Test
    void aNoteWithAClosedLinkIsNotSharedInTheList() throws Exception {
        share("{}");
        change("{\"turnedOff\": true}").andExpect(status().isOk());

        mvc.perform(get("/api/v1/notes").with(raj))
                .andExpect(jsonPath("$.items[0].isShared").value(false));
        showNote().andExpect(jsonPath("$.share.status").value("TURNED_OFF"));
    }

    @Test
    void otherChangesOfTheNoteKeepItsLink() throws Exception {
        String url = urlOf(share("{}"));

        mvc.perform(json(patch("/api/v1/notes/" + noteId), "{\"pinned\": true}").with(raj))
                .andExpect(jsonPath("$.share.url").value(url));
    }

    @Test
    void oneNoteHasOnlyOneLink() throws Exception {
        share("{}");

        share("{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOTE_ALREADY_SHARED"));
        assertThat(countLinks()).isEqualTo(1);
    }

    /** Somebody clicks twice, or has two tabs. */
    @Test
    void twoClicksAtTheSameMomentMakeOneLink() {
        List<Integer> answers = IntStream.range(0, 4)
                .parallel()
                .mapToObj(_ -> statusOf(shareRequest("{}")))
                .sorted()
                .toList();

        assertThat(answers).containsExactly(201, 409, 409, 409);
        assertThat(countLinks()).isEqualTo(1);
    }

    @Test
    void checksTheRulesLikeForALink() throws Exception {
        share("{\"expiresAt\": \"2020-01-01T00:00:00Z\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_END_DATE"));
        share("{\"maxOpens\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_OPEN_LIMIT"));
        share("{\"name\": \"my trip\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        assertThat(countLinks()).isZero();
    }

    @Test
    void aNoteCanHaveItsOwnName() throws Exception {
        String username = "raj" + UUID.randomUUID().toString().replaceAll("[^a-f]", "");
        mvc.perform(json(patch("/api/v1/accounts/me/username"), "{\"username\": \"%s\"}".formatted(username))
                        .with(raj))
                .andExpect(status().isOk());

        String url = urlOf(share("{\"name\": \"Goa-Plan\"}"));

        assertThat(url).endsWith("/s/" + username + "/goa-plan");
        open(url, "{}").andExpect(jsonPath("$.note.title").value("Trip to Goa"));
    }

    @Test
    void theOldLinkWorksAgainAfterOnlyMe() throws Exception {
        String url = urlOf(share("{}"));

        change("{\"turnedOff\": true}").andExpect(jsonPath("$.status").value("TURNED_OFF"));
        assertTurnedOff(url);

        change("{\"turnedOff\": false}").andExpect(jsonPath("$.url").value(url));
        look(url).andExpect(status().isOk());
    }

    @Test
    void aPrivateNoteHasNoLinkToChange() throws Exception {
        for (var request : List.of(
                json(patch("/api/v1/notes/" + noteId + "/share"), "{\"maxOpens\": 5}"),
                delete("/api/v1/notes/" + noteId + "/share"),
                get("/api/v1/notes/" + noteId + "/analytics"),
                get("/api/v1/notes/" + noteId + "/qr-code"))) {

            mvc.perform(request.with(raj))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOTE_NOT_SHARED"));
        }
    }

    @Test
    void afterDeletingTheLinkTheNoteIsPrivateAndCanGetANewOne() throws Exception {
        String oldUrl = urlOf(share("{}"));

        stopSharing().andExpect(status().isNoContent());

        showNote().andExpect(jsonPath("$.share", nullValue()));
        look(oldUrl).andExpect(status().isNotFound());

        assertThat(urlOf(share("{}"))).isNotEqualTo(oldUrl);
    }

    @Test
    void ownersSeeTheNumbersAndGetAQrCode() throws Exception {
        String url = urlOf(share("{}"));
        open(url, "{\"referrer\": \"https://www.instagram.com/p/1\"}");

        mvc.perform(get("/api/v1/notes/" + noteId + "/analytics").with(raj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.opens").value(1));
        mvc.perform(get("/api/v1/notes/" + noteId + "/qr-code").with(raj))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/svg+xml"));
    }

    @Test
    void notesCountForTheSameLimitAsLinks() throws Exception {
        RateLimit limit = new RateLimit("share-hour", 100, Duration.ofHours(1));
        IntStream.range(0, 100).forEach(_ -> rateLimiter.check(limit, raj.id().toString()));

        share("{}").andExpect(status().isTooManyRequests());
    }

    // Visitors

    @Test
    void visitorsSeeWhatItIsBeforeTheyOpenItAndNothingCounts() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 1}"));

        look(url)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("NOTE"))
                .andExpect(jsonPath("$.hasOpenLimit").value(true))
                .andExpect(content().string(not(containsString("Goa"))));

        showNote().andExpect(jsonPath("$.share.openCount").value(0));
    }

    /** The folder, the tags and the pin say something about the owner. */
    @Test
    void visitorsGetOnlyTheTitleTheTextAndTheTime() throws Exception {
        mvc.perform(json(patch("/api/v1/notes/" + noteId), "{\"pinned\": true}").with(raj));
        String url = urlOf(share("{}"));

        String answer = textOf(open(url, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.note.title").value("Trip to Goa"))
                .andExpect(jsonPath("$.note.content.content[0].content[0].text").value("Meet at 9")));

        assertThat(JsonPath.<Map<String, Object>>read(answer, "$.note"))
                .containsOnlyKeys("title", "content", "changedAt");
        assertThat(answer).doesNotContain(noteId, raj.id().toString());
        showNote().andExpect(jsonPath("$.share.openCount").value(1));
    }

    @Test
    void visitorsAlwaysSeeTheLatestText() throws Exception {
        String url = urlOf(share("{}"));
        open(url, "{}").andExpect(jsonPath("$.note.title").value("Trip to Goa"));

        mvc.perform(json(
                                patch("/api/v1/notes/" + noteId + "/text"),
                                "{\"version\": 1, \"title\": \"Trip to Pune\", \"content\": %s}"
                                        .formatted(contentOf("Meet at 10")))
                        .with(raj))
                .andExpect(status().isOk());

        open(url, "{}")
                .andExpect(jsonPath("$.note.title").value("Trip to Pune"))
                .andExpect(jsonPath("$.note.content.content[0].content[0].text").value("Meet at 10"));
    }

    @Test
    void theNoteIsHiddenBehindThePassword() throws Exception {
        String url = urlOf(share("{\"password\": \"goa2026\"}"));

        look(url).andExpect(jsonPath("$.needsPassword").value(true));
        open(url, "{\"password\": \"wrong\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("Goa"))));
        open(url, "{\"password\": \"goa2026\"}")
                .andExpect(jsonPath("$.note.title").value("Trip to Goa"));
    }

    @Test
    void theLimitForOpensCounts() throws Exception {
        String url = urlOf(share("{\"maxOpens\": 1}"));
        open(url, "{}").andExpect(status().isOk());

        open(url, "{}")
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_USED_UP"));
    }

    // The trash

    @Test
    void theLinkIsClosedWhileTheNoteIsInTheTrash() throws Exception {
        String url = urlOf(share("{}"));
        mvc.perform(delete("/api/v1/notes/" + noteId).with(raj)).andExpect(status().isNoContent());

        assertTurnedOff(url);
        change("{\"maxOpens\": 5}").andExpect(status().isNotFound());
        share("{}").andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/notes/" + noteId + "/restore").with(raj))
                .andExpect(jsonPath("$.share.url").value(url));
        open(url, "{}").andExpect(jsonPath("$.note.title").value("Trip to Goa"));
        showNote().andExpect(jsonPath("$.share.openCount").value(1));
    }

    @Test
    void deletingTheNoteForeverDeletesItsLink() throws Exception {
        String url = urlOf(share("{}"));
        mvc.perform(delete("/api/v1/notes/" + noteId).with(raj));

        mvc.perform(delete("/api/v1/trash/NOTE/" + noteId).with(raj)).andExpect(status().isNoContent());

        look(url).andExpect(status().isNotFound());
        assertThat(countLinks()).isZero();
    }

    @Test
    void emptyingTheTrashDeletesOnlyTheLinksOfItsNotes() throws Exception {
        share("{}");
        mvc.perform(delete("/api/v1/notes/" + noteId).with(raj));
        noteId = create("Still here", "Hello");
        String url = urlOf(share("{}"));

        mvc.perform(delete("/api/v1/trash").with(raj)).andExpect(status().isNoContent());

        assertThat(countLinks()).isEqualTo(1);
        look(url).andExpect(status().isOk());
    }

    // Blocked by VeryPlace

    @Test
    void ownersCannotChangeOrDeleteABlockedLinkButKeepTheirNote() throws Exception {
        String url = urlOf(share("{}"));
        sharing.block(linkId(), BlockReason.HARMFUL);

        change("{\"turnedOff\": false}").andExpect(status().isForbidden());
        stopSharing().andExpect(status().isForbidden());
        share("{}").andExpect(status().isConflict());
        look(url).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_BLOCKED"));

        showNote()
                .andExpect(jsonPath("$.title").value("Trip to Goa"))
                .andExpect(jsonPath("$.share.blockReason").value("HARMFUL"));
    }

    /** An admin must still be able to see the block, and to undo it. */
    @Test
    void aBlockedLinkStaysWhenItsNoteIsGone() throws Exception {
        String url = urlOf(share("{}"));
        UUID link = linkId();
        sharing.block(link, BlockReason.HARMFUL);
        mvc.perform(delete("/api/v1/notes/" + noteId).with(raj));
        mvc.perform(delete("/api/v1/trash/NOTE/" + noteId).with(raj));

        assertThat(countLinks()).isEqualTo(1);

        sharing.unblock(link);
        assertTurnedOff(url);
    }

    /** The browser chooses the ID of a new note. So somebody else could choose the ID of a note that is gone. */
    @Test
    void aLinkNeverOpensTheNoteOfAnotherUser() throws Exception {
        String url = urlOf(share("{}"));
        jdbc.sql("DELETE FROM notes WHERE id = ?")
                .param(UUID.fromString(noteId))
                .update();

        TestUser other = users.createAndLogIn();
        mvc.perform(newNote(noteId, "Not yours", "Secret plan").with(other)).andExpect(status().isCreated());

        assertTurnedOff(url);
        mvc.perform(get("/api/v1/notes/" + noteId).with(other)).andExpect(jsonPath("$.share", nullValue()));
    }

    private String create(String title, String text) throws Exception {
        String id = UUID.randomUUID().toString();
        mvc.perform(newNote(id, title, text).with(raj)).andExpect(status().isCreated());

        return id;
    }

    private static MockHttpServletRequestBuilder newNote(String id, String title, String text) {
        return json(
                post("/api/v1/notes"),
                "{\"id\": \"%s\", \"title\": \"%s\", \"content\": %s}".formatted(id, title, contentOf(text)));
    }

    private static String contentOf(String text) {
        return """
                {"type": "doc", "content": [{"type": "paragraph", "content": [{"type": "text", "text": "%s"}]}]}
                """.formatted(text);
    }

    private ResultActions showNote() throws Exception {
        return mvc.perform(get("/api/v1/notes/" + noteId).with(raj)).andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder shareRequest(String rules) {
        return json(post("/api/v1/notes/" + noteId + "/share"), rules).with(raj);
    }

    private ResultActions share(String rules) throws Exception {
        return mvc.perform(shareRequest(rules));
    }

    private ResultActions change(String changes) throws Exception {
        return mvc.perform(
                json(patch("/api/v1/notes/" + noteId + "/share"), changes).with(raj));
    }

    private ResultActions stopSharing() throws Exception {
        return mvc.perform(delete("/api/v1/notes/" + noteId + "/share").with(raj));
    }

    private ResultActions look(String url) throws Exception {
        return mvc.perform(asVisitor(get(apiAddressOf(url))));
    }

    private ResultActions open(String url, String body) throws Exception {
        return mvc.perform(
                asVisitor(json(post(apiAddressOf(url) + "/opens"), body).with(csrf().asHeader())));
    }

    private MockHttpServletRequestBuilder asVisitor(MockHttpServletRequestBuilder request) {
        return request.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140.0.0.0 Safari/537.36")
                .with(sent -> {
                    sent.setRemoteAddr(visitor);

                    return sent;
                });
    }

    private void assertTurnedOff(String url) throws Exception {
        look(url).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_TURNED_OFF"));
        open(url, "{}").andExpect(status().isGone());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String apiAddressOf(String url) {
        return "/api/v1/shared-items/" + url.substring(url.indexOf("/s/") + 3);
    }

    private static String urlOf(ResultActions shared) throws Exception {
        return JsonPath.read(textOf(shared), "$.url");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }

    private int statusOf(MockHttpServletRequestBuilder request) {
        try {
            return mvc.perform(request).andReturn().getResponse().getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private UUID linkId() {
        return jdbc.sql("SELECT id FROM shared_items WHERE account_id = ?")
                .param(raj.id())
                .query(UUID.class)
                .single();
    }

    private int countLinks() {
        return jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ?")
                .param(raj.id())
                .query(Integer.class)
                .single();
    }
}
