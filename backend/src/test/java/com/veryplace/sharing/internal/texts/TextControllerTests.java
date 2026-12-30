package com.veryplace.sharing.internal.texts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.internal.persistence.SharedTextRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/** Texts, from both sides: the owner and the visitors. The rules are the same as for links, so their tests are there. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class TextControllerTests {

    private static final String TEXT = "Meet at 9 at the station.\nBring water!";
    private static final String PASSWORD = "goa2026";
    private static final String CHROME = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/140.0.0.0 Safari/537.36";
    private static final Instant IN_7_DAYS =
            Instant.now().plus(Duration.ofDays(7)).truncatedTo(ChronoUnit.SECONDS);

    private TestUser asha;
    private TestUser ravi;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    SharingService sharing;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @MockitoSpyBean
    SharedTextRepository texts;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
    }

    // Create

    @Test
    void sharesATextWithOnlyTheContent() throws Exception {
        send(asha, Map.of("content", TEXT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(13))
                .andExpect(jsonPath("$.url").value(matchesPattern("http://localhost:3000/s/[2-9b-z]{22}")))
                .andExpect(jsonPath("$.content").value(TEXT))
                .andExpect(jsonPath("$.format").value("PLAIN"))
                .andExpect(jsonPath("$.title").value(nullValue()))
                .andExpect(jsonPath("$.name").value(nullValue()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.hasPassword").value(false))
                .andExpect(jsonPath("$.openCount").value(0));
    }

    @Test
    void sharesATextWithEverything() throws Exception {
        var username = giveUsername(asha);
        var body = Map.of(
                "title",
                " Trip\nto  Goa ",
                "content",
                TEXT,
                "format",
                "CODE",
                "name",
                " My-Trip ",
                "password",
                PASSWORD,
                "maxOpens",
                5,
                "expiresAt",
                IN_7_DAYS);

        send(asha, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value("http://localhost:3000/s/" + username + "/my-trip"))
                .andExpect(jsonPath("$.title").value("Trip to Goa"))
                .andExpect(jsonPath("$.format").value("CODE"))
                .andExpect(jsonPath("$.hasPassword").value(true))
                .andExpect(jsonPath("$.maxOpens").value(5))
                .andExpect(jsonPath("$.expiresAt").value(IN_7_DAYS.toString()))
                .andExpect(content().string(not(containsString(PASSWORD))));
    }

    @Test
    void keepsEverySpaceAndLineBreakOfCode() throws Exception {
        var code = "\n\tif (a < b && c) {\r\n        run(\"<script>\");\n\n}  \n गोवा 🌴 ";
        var text = share(asha, Map.of("content", code, "format", "CODE"));

        show(asha, text).andExpect(jsonPath("$.content").value(code));
        open(text, null).andExpect(jsonPath("$.text.content").value(code));
    }

    // PostgreSQL cannot save the character with the number 0, and half of an emoji breaks the answer.
    @Test
    void removesCharactersThatNobodyCanSee() throws Exception {
        var body = "{\"title\": \"a\\u0000b\\ud83d\", \"content\": \"log\\u0000 line\\ud83d\"}";

        mvc.perform(post("/api/v1/texts")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("ab"))
                .andExpect(jsonPath("$.content").value("log line"));
    }

    @Test
    void anEmptyTitleIsNoTitle() throws Exception {
        send(asha, Map.of("title", " \n ", "content", TEXT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value(nullValue()));
    }

    // 100,000 Hindi letters need 300,000 bytes, so this is also a test for the largest request.
    @Test
    void acceptsTheLongestText() throws Exception {
        var longest = "ग".repeat(100_000);
        var text = share(asha, Map.of("content", longest));

        open(text, null).andExpect(jsonPath("$.text.content").value(longest));
    }

    @ParameterizedTest
    @CsvSource({
        "content, 0, must not be blank",
        "content, 100001, 'must have at most 100,000 characters'",
        "title, 101, must have at most 100 characters"
    })
    void refusesATextOfTheWrongLength(String field, int length, String message) throws Exception {
        var body = new HashMap<String, Object>(Map.of("content", TEXT));
        body.put(field, "a".repeat(length));

        send(asha, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].message").value(message));
    }

    @Test
    void theContentIsNeeded() throws Exception {
        for (var body :
                List.<Map<String, String>>of(Map.of(), Map.of("content", " \n\t "), Map.of("content", "\u0000"))) {
            send(asha, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("content"));
        }
    }

    @ParameterizedTest
    @CsvSource({
        "format, HTML, VALIDATION_FAILED",
        "name, my trip, VALIDATION_FAILED",
        "password, 12345, VALIDATION_FAILED",
        "expiresAt, 2020-01-01T00:00:00Z, INVALID_END_DATE"
    })
    void refusesAWrongValue(String field, String value, String code) throws Exception {
        send(asha, Map.of("content", TEXT, field, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));

        list(asha, null).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void savesNothingWhenTheContentCannotBeSaved() throws Exception {
        doThrow(new IllegalStateException("test")).when(texts).save(any());

        send(asha, Map.of("content", TEXT)).andExpect(status().isInternalServerError());

        assertThat(jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ?")
                        .param(asha.id())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void neverWritesATextOrAPasswordToTheLogs(CapturedOutput output) throws Exception {
        var body = Map.of("title", "privateTitle", "content", "privateText", "password", "privatePassword");
        var text = share(asha, body);

        change(asha, text, body).andExpect(status().isOk());
        send(asha, Map.of("content", "privateText", "title", "privateTitle", "maxOpens", 0));
        change(asha, text, Map.of("content", "privateText", "format", "HTML"));

        assertThat(output).doesNotContain("privateTitle", "privateText", "privatePassword");
        assertThat(new CreateTextRequest("private", "private", null, null, null, "private", null).toString())
                .doesNotContain("private");
        assertThat(new UpdateTextRequest(null, "private", null, null, null, null, null, null).toString())
                .doesNotContain("private");
    }

    // List

    @Test
    void theListShowsOnlyTheStartOfEachText() throws Exception {
        share(asha, Map.of("title", "Long", "content", "🌴".repeat(150) + "a".repeat(5000), "format", "CODE"));
        share(asha, Map.of("content", TEXT));
        share(ravi, Map.of("content", "Not for Asha"));

        list(asha, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].length()").value(13))
                .andExpect(jsonPath("$.items[0].preview").value(TEXT))
                .andExpect(jsonPath("$.items[1].title").value("Long"))
                .andExpect(jsonPath("$.items[1].format").value("CODE"))
                .andExpect(jsonPath("$.items[1].preview").value("🌴".repeat(150) + "a".repeat(50)))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void sends20TextsAtATime() throws Exception {
        jdbc.sql("UPDATE accounts SET created_at = now() - interval '2 days' WHERE id = ?")
                .param(asha.id())
                .update();

        var created = new ArrayList<String>();

        for (int i = 0; i < 21; i++) {
            created.addFirst(share(asha, Map.of("content", "Text " + i)).toString());
        }

        var first = bodyOf(list(asha, null));
        var second = bodyOf(list(asha, JsonPath.read(first, "$.nextCursor")));

        assertThat(JsonPath.<List<String>>read(first, "$.items[*].id")).isEqualTo(created.subList(0, 20));
        assertThat(JsonPath.<List<String>>read(second, "$.items[*].id")).isEqualTo(created.subList(20, 21));
        assertThat(JsonPath.<String>read(second, "$.nextCursor")).isNull();
    }

    @Test
    void theListIsEmptyBeforeTheFirstText() throws Exception {
        list(asha, null).andExpect(jsonPath("$.items.length()").value(0));
    }

    // Links and texts are different things, also when both belong to the same user.
    @Test
    void aLinkIsNotAText() throws Exception {
        var text = share(asha, Map.of("content", TEXT));
        var link = UUID.fromString(JsonPath.read(
                bodyOf(mvc.perform(post("/api/v1/links")
                                .with(asha)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"targetUrl\": \"https://example.com\"}"))
                        .andExpect(status().isCreated())),
                "$.id"));

        list(asha, null).andExpect(jsonPath("$.items.length()").value(1));

        for (var answer : List.of(
                show(asha, link),
                change(asha, link, Map.of("maxOpens", 5)),
                remove(asha, link),
                mvc.perform(get("/api/v1/texts/{id}/analytics", link).with(asha)),
                mvc.perform(get("/api/v1/links/{id}", text).with(asha)),
                mvc.perform(delete("/api/v1/links/{id}", text).with(asha)))) {
            answer.andExpect(status().isNotFound());
        }

        show(asha, text).andExpect(status().isOk());
        mvc.perform(get("/api/v1/links/{id}", link).with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxOpens").value(nullValue()));
    }

    // Change

    @Test
    void changesOnlyWhatTheRequestHas() throws Exception {
        var text = share(asha, Map.of("title", "Trip", "content", TEXT, "format", "CODE", "maxOpens", 5));
        var before = bodyOf(show(asha, text));

        assertThat(bodyOf(change(asha, text, Map.of()))).isEqualTo(before);

        change(asha, text, Map.of("content", "Meet at 10", "maxOpens", 6))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Meet at 10"))
                .andExpect(jsonPath("$.title").value("Trip"))
                .andExpect(jsonPath("$.format").value("CODE"))
                .andExpect(jsonPath("$.maxOpens").value(6));
        open(text, null)
                .andExpect(jsonPath("$.text.content").value("Meet at 10"))
                .andExpect(jsonPath("$.text.title").value("Trip"));

        change(asha, text, Map.of("title", " Goa ", "format", "PLAIN"))
                .andExpect(jsonPath("$.title").value("Goa"))
                .andExpect(jsonPath("$.format").value("PLAIN"));

        var after = bodyOf(change(asha, text, Map.of("turnedOff", true)));

        assertThat(bodyOf(show(asha, text))).isEqualTo(after);
    }

    @Test
    void nullOrAnEmptyTextRemovesTheTitle() throws Exception {
        for (var empty : new String[] {null, " "}) {
            var text = share(asha, Map.of("title", "Trip", "content", TEXT));
            var body = new HashMap<String, Object>();
            body.put("title", empty);

            change(asha, text, body)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title").value(nullValue()));
        }
    }

    @ParameterizedTest
    @CsvSource({"content, 0", "content, 100001", "title, 101", "name, 0"})
    void aWrongValueChangesNothing(String field, int length) throws Exception {
        var text = share(asha, Map.of("content", TEXT));
        var before = bodyOf(show(asha, text));

        change(asha, text, Map.of("turnedOff", true, field, "a".repeat(length)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(field));

        assertThat(bodyOf(show(asha, text))).isEqualTo(before);
    }

    @Test
    void theOwnerCannotChangeOrDeleteABlockedText() throws Exception {
        var text = share(asha, Map.of("content", TEXT));
        sharing.block(text, BlockReason.PHISHING);

        for (var answer : List.of(change(asha, text, Map.of("content", "Nice text")), remove(asha, text))) {
            answer.andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("SHARED_ITEM_LOCKED"));
        }

        show(asha, text)
                .andExpect(jsonPath("$.content").value(TEXT))
                .andExpect(jsonPath("$.blockReason").value("PHISHING"));
        open(text, null).andExpect(status().isGone()).andExpect(content().string(not(containsString("station"))));
    }

    // Delete

    @Test
    void deletesATextForGood() throws Exception {
        var text = share(asha, Map.of("content", TEXT));
        var code = codeOf(text);

        remove(asha, text).andExpect(status().isNoContent());

        show(asha, text).andExpect(status().isNotFound());
        visit(get("/api/v1/shared-items/" + code), CHROME).andExpect(status().isNotFound());
        assertThat(texts.existsById(text)).isFalse();
    }

    // Visitors

    // The page asks first, and then opens the text itself. So one visit counts only once.
    @Test
    void lookingAtATextShowsAndCountsNothing() throws Exception {
        var text = share(asha, Map.of("title", "Trip", "content", TEXT));

        look(text)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$.kind").value("TEXT"))
                .andExpect(jsonPath("$.needsPassword").value(false))
                .andExpect(jsonPath("$.hasOpenLimit").value(false))
                .andExpect(jsonPath("$.targetUrl").value(nullValue()));
        show(asha, text).andExpect(jsonPath("$.openCount").value(0));

        open(text, null)
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$.editKey").value(nullValue()))
                .andExpect(jsonPath("$.encryptedText").value(nullValue()))
                .andExpect(jsonPath("$.targetUrl").value(nullValue()))
                .andExpect(jsonPath("$.text.length()").value(3))
                .andExpect(jsonPath("$.text.title").value("Trip"))
                .andExpect(jsonPath("$.text.content").value(TEXT))
                .andExpect(jsonPath("$.text.format").value("PLAIN"));
        show(asha, text).andExpect(jsonPath("$.openCount").value(1));
    }

    @Test
    void aTextWithAPasswordAndALimitShowsNothingBefore() throws Exception {
        var text = share(asha, Map.of("title", "Trip", "content", TEXT, "password", PASSWORD, "maxOpens", 1));

        look(text)
                .andExpect(jsonPath("$.needsPassword").value(true))
                .andExpect(jsonPath("$.hasOpenLimit").value(true));

        for (var password : new String[] {null, "goa2025"}) {
            open(text, password)
                    .andExpect(status().is4xxClientError())
                    .andExpect(content().string(not(containsString("station"))))
                    .andExpect(content().string(not(containsString("Trip"))));
        }

        open(text, PASSWORD).andExpect(jsonPath("$.text.content").value(TEXT));
        open(text, PASSWORD).andExpect(jsonPath("$.code").value("SHARED_ITEM_USED_UP"));
    }

    @Test
    void theOwnerSeesTheNumbersOfAText() throws Exception {
        var text = share(asha, Map.of("content", TEXT));

        open(text, null).andExpect(status().isOk());
        visit(opening(text, null), "Googlebot/2.1")
                .andExpect(jsonPath("$.text.content").value(TEXT));

        mvc.perform(get("/api/v1/texts/{id}/analytics", text).with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.opens").value(1))
                .andExpect(jsonPath("$.days.length()").value(30))
                .andExpect(jsonPath("$.devices[0].device").value("COMPUTER"));
    }

    private UUID share(TestUser user, Map<String, ?> body) throws Exception {
        return UUID.fromString(JsonPath.read(bodyOf(send(user, body).andExpect(status().isCreated())), "$.id"));
    }

    private ResultActions send(TestUser user, Map<String, ?> body) throws Exception {
        return mvc.perform(post("/api/v1/texts")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions list(TestUser user, String cursor) throws Exception {
        var request = get("/api/v1/texts").with(user);

        return mvc.perform(cursor == null ? request : request.param("cursor", cursor));
    }

    private ResultActions show(TestUser user, UUID text) throws Exception {
        return mvc.perform(get("/api/v1/texts/{textId}", text).with(user));
    }

    private ResultActions change(TestUser user, UUID text, Map<String, ?> body) throws Exception {
        return mvc.perform(patch("/api/v1/texts/{textId}", text)
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions remove(TestUser user, UUID text) throws Exception {
        return mvc.perform(delete("/api/v1/texts/{textId}", text).with(user));
    }

    /** What our page asks before it shows anything. */
    private ResultActions look(UUID text) throws Exception {
        return visit(get("/api/v1/shared-items/{code}", codeOf(text)), CHROME);
    }

    private ResultActions open(UUID text, String password) throws Exception {
        return visit(opening(text, password), CHROME);
    }

    private MockHttpServletRequestBuilder opening(UUID text, String password) {
        return post("/api/v1/shared-items/{code}/opens", codeOf(text))
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(password == null ? "{}" : json.writeValueAsString(Map.of("password", password)));
    }

    private ResultActions visit(MockHttpServletRequestBuilder request, String userAgent) throws Exception {
        return mvc.perform(request.header("User-Agent", userAgent));
    }

    private String giveUsername(TestUser user) {
        var username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, user.id())
                .update();

        return username;
    }

    private String codeOf(UUID text) {
        return jdbc.sql("SELECT code FROM shared_items WHERE id = ?")
                .param(text)
                .query(String.class)
                .single();
    }

    private static String bodyOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
