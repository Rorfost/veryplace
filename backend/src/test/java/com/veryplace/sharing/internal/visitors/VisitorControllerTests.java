package com.veryplace.sharing.internal.visitors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class VisitorControllerTests {

    private static final String WEBSITE = "https://example.com/goa-trip?day=2";
    private static final String PASSWORD = "goa2026";

    // A new network for each test, because the limits really save their numbers.
    private String visitor = AccountTestConfiguration.newAddress();
    private String userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140.0.0.0 Safari/537.36";

    private TestUser asha;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    SharingService sharing;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
    }

    // Without a password and without a limit

    @Test
    void aSimpleLinkOpensAtOnceAndCounts() throws Exception {
        var link = createLink(Map.of());

        look(link)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$.kind").value("LINK"))
                .andExpect(jsonPath("$.needsPassword").value(false))
                .andExpect(jsonPath("$.hasOpenLimit").value(false))
                .andExpect(jsonPath("$.website").value(nullValue()))
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE));

        assertThat(openCountOf(link)).isOne();
    }

    @Test
    void capitalLettersInACodeAreFine() throws Exception {
        var link = createLink(Map.of());

        look(link.toUpperCase(Locale.ROOT)).andExpect(jsonPath("$.targetUrl").value(WEBSITE));
        open(link.toUpperCase(Locale.ROOT), null)
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE));
    }

    // Own names

    @Test
    void aNameOpensTheSameLinkAsTheCode() throws Exception {
        var username = giveUsername(asha, null);
        var link = createLink(Map.of("name", "my-trip"));

        look(username + "/my-trip").andExpect(jsonPath("$.targetUrl").value(WEBSITE));
        look(username.toUpperCase(Locale.ROOT) + "/My-Trip")
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE));
        open(username + "/my-trip", null).andExpect(jsonPath("$.targetUrl").value(WEBSITE));
        look(link).andExpect(jsonPath("$.targetUrl").value(WEBSITE));

        assertThat(openCountOf(link)).isEqualTo(4);
    }

    @Test
    void anOldUsernameStillOpensTheLink() throws Exception {
        var oldUsername = giveUsername(asha, "now() - interval '90 days'");
        giveUsername(asha, null);
        createLink(Map.of("name", "my-trip"));

        look(oldUsername + "/my-trip").andExpect(jsonPath("$.targetUrl").value(WEBSITE));
    }

    @Test
    void theNameOfAnotherUserOpensNothing() throws Exception {
        var ravi = users.createAndLogIn();
        giveUsername(asha, null);
        createLink(Map.of("name", "my-trip"));

        assertRefused(look(giveUsername(ravi, null) + "/my-trip"), 404, "SHARED_ITEM_NOT_FOUND");
    }

    // With a limit

    @Test
    void lookingAtALinkWithALimitCountsNothing() throws Exception {
        var link = createLink(Map.of("maxOpens", 1));

        for (int i = 0; i < 3; i++) {
            look(link)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.needsPassword").value(false))
                    .andExpect(jsonPath("$.hasOpenLimit").value(true))
                    .andExpect(jsonPath("$.targetUrl").value(nullValue()));
        }

        assertThat(openCountOf(link)).isZero();

        open(link, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE))
                .andExpect(jsonPath("$.editKey").value(nullValue()))
                .andExpect(jsonPath("$.text").value(nullValue()))
                .andExpect(jsonPath("$.file").value(nullValue()));

        assertRefused(open(link, null), 410, "SHARED_ITEM_USED_UP");
        assertRefused(look(link), 410, "SHARED_ITEM_USED_UP");
        assertThat(openCountOf(link)).isOne();
    }

    // With a password

    @Test
    void aLinkWithAPasswordShowsNothingBefore() throws Exception {
        var link = createLink(Map.of("password", PASSWORD));

        look(link)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.needsPassword").value(true))
                .andExpect(jsonPath("$.hasOpenLimit").value(false))
                .andExpect(jsonPath("$.targetUrl").value(nullValue()))
                .andExpect(content().string(not(containsString("example.com"))));

        assertRefused(open(link, null), 403, "SHARE_PASSWORD_NEEDED");
        assertRefused(open(link, ""), 403, "SHARE_PASSWORD_NEEDED");
        assertRefused(open(link, "goa2025"), 400, "WRONG_SHARE_PASSWORD");
        assertThat(openCountOf(link)).isZero();

        open(link, PASSWORD).andExpect(jsonPath("$.targetUrl").value(WEBSITE));
        assertThat(openCountOf(link)).isOne();
    }

    @Test
    void tooManyWrongPasswordsStopOnlyThisVisitor() throws Exception {
        var link = createLink(Map.of("password", PASSWORD));

        for (int i = 0; i < 10; i++) {
            assertRefused(open(link, "wrong-" + i), 400, "WRONG_SHARE_PASSWORD");
        }

        assertRefused(open(link, PASSWORD), 429, "TOO_MANY_REQUESTS");

        visitor = AccountTestConfiguration.newAddress();
        open(link, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void refusesAPasswordThatIsTooLong() throws Exception {
        var link = createLink(Map.of("password", PASSWORD));

        open(link, "a".repeat(73))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("password"));
    }

    @Test
    void theTypedPasswordIsNeverInTheLogs(CapturedOutput output) throws Exception {
        var link = createLink(Map.of("password", PASSWORD));

        open(link, "my-private-guess");
        open(link, "my-private-guess".repeat(10));

        assertThat(new OpenRequest("my-private-guess", null).toString()).doesNotContain("guess");
        assertThat(output).doesNotContain("my-private-guess");
    }

    // Closed

    @ParameterizedTest
    @CsvSource({
        "turned_off_at = now(), SHARED_ITEM_TURNED_OFF",
        "expires_at = now(), SHARED_ITEM_EXPIRED",
    })
    void aClosedLinkSaysWhy(String change, String code) throws Exception {
        var link = createLink(Map.of("password", PASSWORD));

        jdbc.sql("UPDATE shared_items SET created_at = now() - interval '1 day', %s WHERE code = ?".formatted(change))
                .param(link)
                .update();

        assertRefused(look(link), 410, code);
        assertRefused(open(link, PASSWORD), 410, code);
    }

    @Test
    void aBlockedLinkStaysClosed() throws Exception {
        var link = createLink(Map.of());

        sharing.block(
                jdbc.sql("SELECT id FROM shared_items WHERE code = ?")
                        .param(link)
                        .query(UUID.class)
                        .single(),
                BlockReason.PHISHING);

        assertRefused(look(link), 410, "SHARED_ITEM_BLOCKED");
        assertRefused(open(link, null), 410, "SHARED_ITEM_BLOCKED");
        assertThat(openCountOf(link)).isZero();
    }

    @Test
    void theLinksOfADeletedAccountAreTurnedOff() throws Exception {
        var username = giveUsername(asha, null);
        var link = createLink(Map.of("name", "my-trip"));

        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(asha.id())
                .update();

        assertRefused(look(link), 410, "SHARED_ITEM_TURNED_OFF");
        assertRefused(look(username + "/my-trip"), 410, "SHARED_ITEM_TURNED_OFF");
    }

    // Links that do not exist

    @Test
    void anUnknownLinkIsNotFound() throws Exception {
        assertRefused(look("k7m2xq9r"), 404, "SHARED_ITEM_NOT_FOUND");
        assertRefused(look("nobody_" + UUID.randomUUID() + "/my-trip"), 404, "SHARED_ITEM_NOT_FOUND");
        assertRefused(open("k7m2xq9r", null), 404, "SHARED_ITEM_NOT_FOUND");
        assertRefused(open("nobody/my-trip", null), 404, "SHARED_ITEM_NOT_FOUND");
    }

    @Test
    void someoneWhoGuessesLinksMustWait() throws Exception {
        var link = createLink(Map.of());

        for (int i = 0; i < 98; i++) {
            rateLimiter.check(new RateLimit("unknown-link", 100, Duration.ofMinutes(10)), visitor);
        }

        assertRefused(look("guess"), 404, "SHARED_ITEM_NOT_FOUND");
        assertRefused(open("nobody/guess", null), 404, "SHARED_ITEM_NOT_FOUND");

        assertRefused(look("guess"), 429, "TOO_MANY_REQUESTS");
        // Otherwise the next right guess would still open something.
        assertRefused(look(link).andExpect(header().exists("Retry-After")), 429, "TOO_MANY_REQUESTS");
        assertRefused(open(link, null), 429, "TOO_MANY_REQUESTS");

        visitor = AccountTestConfiguration.newAddress();
        look(link).andExpect(status().isOk());
    }

    @Test
    void linksThatExistDoNotCountAsGuesses() throws Exception {
        var link = createLink(Map.of());

        for (int i = 0; i < 101; i++) {
            look(link).andExpect(status().isOk());
        }
    }

    // Numbers for the owner

    @Test
    void countsWhereTheVisitorOfASimpleLinkCameFrom() throws Exception {
        var link = createLink(Map.of());

        send(get("/api/v1/shared-items/" + link).header("Referer", "https://l.instagram.com/?u=secret"))
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE));

        assertThat(countsOf(link)).containsExactly("instagram.com COMPUTER 1");
    }

    // The browser sends our own page as the "Referer" of the click, so the page says where the visitor was before.
    @Test
    void countsWhereTheVisitorCameFromBeforeOurPage() throws Exception {
        var link = createLink(Map.of("maxOpens", 5));
        var body = Map.of("referrer", "https://www.instagram.com/");

        send(post("/api/v1/shared-items/" + link + "/opens")
                        .with(csrf().asHeader())
                        .header("Referer", "https://veryplace.example/s/" + link)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isOk());

        assertThat(countsOf(link)).containsExactly("instagram.com COMPUTER 1");
    }

    @Test
    void aWrongReferrerNeverStopsAVisitor() throws Exception {
        var link = createLink(Map.of("maxOpens", 5));

        for (var referrer : List.of("", "nonsense \u0000", "https://" + "a".repeat(100_000) + ".com")) {
            send(post("/api/v1/shared-items/" + link + "/opens")
                            .with(csrf().asHeader())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("referrer", referrer))))
                    .andExpect(status().isOk());
        }

        assertThat(countsOf(link)).containsExactly(" COMPUTER 3");
    }

    @Test
    void thePreviewOfAChatAppWorksButDoesNotCount() throws Exception {
        var link = createLink(Map.of());
        userAgent = "WhatsApp/2.22.20.72 A";

        look(link).andExpect(jsonPath("$.targetUrl").value(WEBSITE));

        assertThat(openCountOf(link)).isZero();
        assertThat(countsOf(link)).isEmpty();
    }

    /** Creates a link with these rules, and returns its code. */
    private String createLink(Map<String, Object> rules) throws Exception {
        var body = new HashMap<>(rules);
        body.put("targetUrl", WEBSITE);

        var answer = mvc.perform(post("/api/v1/links")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return jdbc.sql("SELECT code FROM shared_items WHERE id = ?::uuid")
                .param(JsonPath.<String>read(answer, "$.id"))
                .query(String.class)
                .single();
    }

    /** @param replacedAt a time in SQL for an old username */
    private String giveUsername(TestUser user, String replacedAt) {
        var username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        jdbc.sql("INSERT INTO usernames (username, account_id, replaced_at) VALUES (?, ?, %s)".formatted(replacedAt))
                .params(username, user.id())
                .update();

        return username;
    }

    private ResultActions look(String link) throws Exception {
        return send(get("/api/v1/shared-items/" + link));
    }

    private ResultActions open(String link, String password) throws Exception {
        return send(post("/api/v1/shared-items/" + link + "/opens")
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(password == null ? "{}" : json.writeValueAsString(Map.of("password", password))));
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(sent -> {
            sent.setRemoteAddr(visitor);
            sent.addHeader("User-Agent", userAgent);

            return sent;
        }));
    }

    private static void assertRefused(ResultActions answer, int status, String code) throws Exception {
        answer.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
    }

    /** Such as "instagram.com PHONE 2". The website is empty when we do not know it. */
    private List<String> countsOf(String code) {
        return jdbc.sql("""
                        SELECT concat_ws(' ', website, device, opens)
                        FROM open_counts JOIN shared_items ON shared_item_id = id
                        WHERE code = ?
                        """).param(code).query(String.class).list();
    }

    private long openCountOf(String code) {
        return jdbc.sql("SELECT open_count FROM shared_items WHERE code = ?")
                .param(code)
                .query(Long.class)
                .single();
    }
}
