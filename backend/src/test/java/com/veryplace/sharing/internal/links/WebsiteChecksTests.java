package com.veryplace.sharing.internal.links;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The check against known bad websites, together with the rest of the app. */
@AppTest
class WebsiteChecksTests {

    private static final FakeWebRisk GOOGLE = new FakeWebRisk();

    private TestUser asha;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    SharingService sharing;

    @Autowired
    TestCollections collections;

    @Autowired
    JdbcClient jdbc;

    @DynamicPropertySource
    static void useOurGoogle(DynamicPropertyRegistry settings) {
        settings.add("veryplace.web-risk.api-key", () -> FakeWebRisk.KEY);
        settings.add("veryplace.web-risk.address", GOOGLE::address);
    }

    @BeforeEach
    void logIn() throws Exception {
        GOOGLE.reset();
        asha = users.createAndLogIn();
    }

    @AfterAll
    static void stopGoogle() {
        GOOGLE.stop();
    }

    // When the owner saves an address

    @Test
    void aNewLinkToADangerousWebsiteIsRefused() throws Exception {
        GOOGLE.sayDangerous(inOneHour());

        create("")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LINK_TARGET_DANGEROUS"));

        assertThat(jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ?")
                        .param(asha.id())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void theNewAddressOfALinkIsCheckedToo() throws Exception {
        var link = createLink("");
        GOOGLE.sayDangerous(inOneHour());

        change(link, "{\"targetUrl\": \"https://bad.example\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LINK_TARGET_DANGEROUS"));

        // The old address still works, and its answer is not too old.
        look(link).andExpect(jsonPath("$.targetUrl").value("https://example.com/goa?day=2"));
        assertThat(GOOGLE.questions()).hasSize(2);
    }

    @Test
    void aChangeOfTheRulesAsksNobody() throws Exception {
        var link = createLink("");

        change(link, "{\"turnedOff\": true}").andExpect(status().isOk());

        assertThat(GOOGLE.questions()).hasSize(1);
    }

    @Test
    void aLinkIsSavedWhenGoogleDoesNotAnswerAndIsCheckedLater() throws Exception {
        GOOGLE.fail(503);
        var link = createLink("");

        GOOGLE.sayDangerous(inOneHour());

        assertDangerous(look(link));
    }

    // When somebody opens a link

    @Test
    void anOpenAsksOnlyOneTimeInADay() throws Exception {
        var link = createLink("");

        look(link).andExpect(status().isOk());
        look(link).andExpect(status().isOk());
        assertThat(GOOGLE.questions()).hasSize(1);

        makeTheAnswerOld(link);

        look(link).andExpect(status().isOk());
        look(link).andExpect(status().isOk());
        assertThat(GOOGLE.questions()).hasSize(2);
    }

    @Test
    void aLinkStopsWhenItsWebsiteBecomesDangerous() throws Exception {
        var link = createLink("");
        makeTheAnswerOld(link);
        GOOGLE.sayDangerous(inOneHour());

        assertDangerous(look(link));
        assertDangerous(open(link));

        show(link)
                .andExpect(jsonPath("$.status").value("BLOCKED"))
                .andExpect(jsonPath("$.blockReason").value("DANGEROUS_WEBSITE"))
                .andExpect(jsonPath("$.openCount").value(0));

        // One question for the new link, and one for everything after it.
        assertThat(GOOGLE.questions()).hasSize(2);
    }

    @Test
    void aLinkWithAPasswordStopsBeforeItAsksForThePassword() throws Exception {
        var link = createLink(", \"password\": \"goa2026\"");
        makeTheAnswerOld(link);
        GOOGLE.sayDangerous(inOneHour());

        assertDangerous(look(link));
        assertDangerous(open(link));
    }

    @Test
    void aLinkWorksAgainWhenItsWebsiteIsFineAgain() throws Exception {
        var link = createLink("");
        makeTheAnswerOld(link);
        GOOGLE.sayDangerous(inOneHour());
        assertDangerous(look(link));

        makeTheAnswerOld(link);
        GOOGLE.saySafe();

        look(link).andExpect(status().isOk());
        show(link)
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.blockReason").value(nullValue()));
    }

    @Test
    void theOwnerDoesNotSeeAnOldWarning() throws Exception {
        var link = createLink("");
        makeTheAnswerOld(link);
        GOOGLE.sayDangerous(inOneHour());
        show(link).andExpect(jsonPath("$.status").value("BLOCKED"));

        makeTheAnswerOld(link);
        GOOGLE.saySafe();

        show(link).andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @ParameterizedTest
    @EnumSource(mode = Mode.EXCLUDE, names = "DANGEROUS_WEBSITE")
    void aBlockOfAPersonStays(BlockReason reason) throws Exception {
        var link = createLink("");
        sharing.block(link, reason);

        makeTheAnswerOld(link);
        GOOGLE.sayDangerous(inOneHour());
        look(link).andExpect(jsonPath("$.code").value("SHARED_ITEM_BLOCKED"));

        makeTheAnswerOld(link);
        GOOGLE.saySafe();
        look(link).andExpect(jsonPath("$.code").value("SHARED_ITEM_BLOCKED"));

        show(link).andExpect(jsonPath("$.blockReason").value(reason.name()));
    }

    @Test
    void visitorsDoNotWaitAgainAndAgainWhenGoogleIsDown() throws Exception {
        var link = createLink("");
        makeTheAnswerOld(link);
        GOOGLE.fail(503);

        look(link).andExpect(status().isOk());
        look(link).andExpect(status().isOk());

        assertThat(GOOGLE.questions()).hasSize(2);
    }

    @Test
    void onlyOneOfManyVisitorsAsks() throws Exception {
        var link = createLink("");
        makeTheAnswerOld(link);
        GOOGLE.waitBeforeEveryAnswer(Duration.ofMillis(300));

        IntStream.range(0, 8).parallel().forEach(_ -> {
            try {
                look(link).andExpect(status().isOk());
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        });

        assertThat(GOOGLE.questions()).hasSize(2);
    }

    @Test
    void anAnswerAboutTheOldAddressDoesNotStopTheNewOne() throws Exception {
        var link = createLink("");
        makeTheAnswerOld(link);
        GOOGLE.waitBeforeEveryAnswer(Duration.ofMillis(500));
        GOOGLE.sayDangerous(inOneHour());

        var visitor = Thread.startVirtualThread(() -> {
            try {
                look(link);
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        });

        Thread.sleep(200);
        jdbc.sql("UPDATE short_links SET target_url = 'https://good.example' WHERE shared_item_id = ?")
                .param(link)
                .update();
        visitor.join();

        assertThat(jdbc.sql("SELECT blocked_at IS NULL FROM shared_items WHERE id = ?")
                        .param(link)
                        .query(Boolean.class)
                        .single())
                .isTrue();
    }

    private static Instant inOneHour() {
        return Instant.now().plusSeconds(3600);
    }

    private void makeTheAnswerOld(UUID link) {
        jdbc.sql("UPDATE short_links SET check_again_at = now() - interval '1 second' WHERE shared_item_id = ?")
                .param(link)
                .update();
    }

    private static void assertDangerous(ResultActions answer) throws Exception {
        answer.andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_DANGEROUS"));
    }

    /** @param rules such as {@code , "password": "goa2026"} */
    // A bookmark leads directly to its website, without our own page in between. So a shared collection checks it.

    @Test
    void visitorsOfACollectionNeverGetADangerousWebsite() throws Exception {
        String trip = collections.create(asha, "Trip to Goa");
        collections.addNew(asha, trip, ThingKind.NOTE, "Hotel");
        collections.addNew(asha, trip, ThingKind.BOOKMARK, "Free tickets");
        GOOGLE.sayDangerous(Instant.now().plus(Duration.ofHours(1)));

        assertVisitorsSee(trip, "Hotel");
        collections
                .open(asha, trip)
                .andExpect(jsonPath("$.things[1].hiddenBecause").value("DANGEROUS_WEBSITE"));
    }

    /** Otherwise nobody could use a collection while Google is down. */
    @Test
    void aCollectionShowsTheWebsiteWhenGoogleDoesNotAnswer() throws Exception {
        String trip = collections.create(asha, "Trip to Goa");
        collections.addNew(asha, trip, ThingKind.BOOKMARK, "Tickets");
        GOOGLE.fail(503);

        assertVisitorsSee(trip, "Tickets");
    }

    private void assertVisitorsSee(String trip, String name) throws Exception {
        String shared = mvc.perform(post("/api/v1/collections/" + trip + "/share")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String url = JsonPath.read(shared, "$.url");

        String opened = mvc.perform(post("/api/v1/shared-items/" + url.substring(url.indexOf("/s/") + 3) + "/opens")
                        .with(csrf().asHeader())
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0) Chrome/140.0.0.0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        mvc.perform(get("/api/v1/shared-collection")
                        .header("X-Visit-Key", JsonPath.<String>read(opened, "$.collection.visitKey")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.things[*].name", contains(name)));
    }

    private ResultActions create(String rules) throws Exception {
        return mvc.perform(post("/api/v1/links")
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetUrl\": \"https://example.com/goa?day=2\"" + rules + "}"));
    }

    private UUID createLink(String rules) throws Exception {
        var answer = create(rules)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(answer, "$.id"));
    }

    private ResultActions change(UUID link, String changes) throws Exception {
        return mvc.perform(patch("/api/v1/links/" + link)
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content(changes));
    }

    private ResultActions show(UUID link) throws Exception {
        return mvc.perform(get("/api/v1/links/" + link).with(asha));
    }

    private ResultActions look(UUID link) throws Exception {
        return mvc.perform(get("/api/v1/shared-items/" + codeOf(link)).header("User-Agent", "Mozilla/5.0 Chrome/140"));
    }

    private ResultActions open(UUID link) throws Exception {
        return mvc.perform(post("/api/v1/shared-items/" + codeOf(link) + "/opens")
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
    }

    private String codeOf(UUID link) {
        return jdbc.sql("SELECT code FROM shared_items WHERE id = ?")
                .param(link)
                .query(String.class)
                .single();
    }
}
