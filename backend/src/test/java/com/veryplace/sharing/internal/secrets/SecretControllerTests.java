package com.veryplace.sharing.internal.secrets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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
import tools.jackson.databind.json.JsonMapper;

/** Secrets, from both sides: the owner and the visitors. The tests for the end date and the password are with links. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class SecretControllerTests {

    /** What the browser sends. For our server it is only a row of characters. */
    private static final String LOCKED = "bG9ja2VkLXdpdGgtYS1rZXktdGhhdC1vbmx5LXRoZS1saW5rLWhhcw_-";

    private static final String PASSWORD = "goa2026";

    private TestUser asha;
    private TestUser ravi;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    SharingService sharing;

    @Autowired
    SecretService secrets;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
    }

    // Create

    @Test
    void sharesASecretThatLives7Days() throws Exception {
        var answer = bodyOf(send(asha, Map.of("encryptedText", LOCKED))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$.url").value(matchesPattern("http://localhost:3000/s/[2-9b-z]{22}")))
                .andExpect(jsonPath("$.label").value(nullValue()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.hasPassword").value(false))
                .andExpect(jsonPath("$.openedAt").value(nullValue())));

        assertThat(Instant.parse(JsonPath.read(answer, "$.expiresAt")))
                .isCloseTo(Instant.now().plus(Duration.ofDays(7)), within(1, ChronoUnit.MINUTES));
        assertThat(answer).doesNotContain(LOCKED);
    }

    @Test
    void theOwnerChoosesALabelAnEndDateAndAPassword() throws Exception {
        var in30Days = Instant.now().plus(Duration.ofDays(30)).truncatedTo(ChronoUnit.SECONDS);
        var body = Map.of(
                "encryptedText", LOCKED, "label", " Wi-Fi\nfor  Ravi ", "expiresAt", in30Days, "password", PASSWORD);

        send(asha, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.label").value("Wi-Fi for Ravi"))
                .andExpect(jsonPath("$.expiresAt").value(in30Days.toString()))
                .andExpect(jsonPath("$.hasPassword").value(true))
                .andExpect(content().string(not(containsString(PASSWORD))));
    }

    @Test
    void acceptsTheLongestSecret() throws Exception {
        var longest = "x".repeat(53_371);
        var secret = share(asha, Map.of("encryptedText", longest));

        open(secret, null).andExpect(jsonPath("$.encryptedText").value(longest));
    }

    @ParameterizedTest
    @CsvSource({
        "''",
        "too-short",
        // Not locked at all. This finds a mistake in our own page, before a readable secret gets into the database.
        "'The password of the Wi-Fi is mango2026, please delete this later!'",
        "bG9ja2VkLXdpdGgtYS1rZXktdGhhdC1vbmx5LXRoZS1saW5rLWhhcw+/"
    })
    void refusesATextThatIsNotLocked(String text) throws Exception {
        send(asha, Map.of("encryptedText", text))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("encryptedText"));
    }

    @Test
    void refusesASecretThatIsMissingOrTooLong() throws Exception {
        for (var body : List.<Map<String, String>>of(Map.of(), Map.of("encryptedText", "x".repeat(53_372)))) {
            send(asha, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("encryptedText"));
        }
    }

    @Test
    void refusesAnEndDateThatIsTooSoonOrTooLate() throws Exception {
        var in31Days = Instant.now().plus(Duration.ofDays(31)).toString();

        send(asha, Map.of("encryptedText", LOCKED, "expiresAt", in31Days))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SECRET_END_DATE"));
        send(asha, Map.of("encryptedText", LOCKED, "expiresAt", "2020-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_END_DATE"));

        list(asha).andExpect(jsonPath("$.items.length()").value(0));
    }

    // Visitors

    @Test
    void lookingAtASecretDoesNotUseItUp() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED, "label", "Wi-Fi"));

        for (int i = 0; i < 3; i++) {
            look(secret)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(6))
                    .andExpect(jsonPath("$.kind").value("SECRET"))
                    .andExpect(jsonPath("$.needsPassword").value(false))
                    .andExpect(jsonPath("$.hasOpenLimit").value(true))
                    .andExpect(jsonPath("$.website").value(nullValue()))
                    .andExpect(jsonPath("$.targetUrl").value(nullValue()));
        }

        show(asha, secret).andExpect(jsonPath("$.openedAt").value(nullValue()));
        assertThat(savedTextOf(secret)).isEqualTo(LOCKED);
    }

    @Test
    void opensOneTimeAndIsGone() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED, "label", "Wi-Fi"));

        open(secret, null)
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$.editKey").value(nullValue()))
                .andExpect(jsonPath("$.encryptedText").value(LOCKED))
                .andExpect(content().string(not(containsString("Wi-Fi"))));
        assertThat(savedTextOf(secret)).isNull();

        for (var answer : List.of(open(secret, null), look(secret))) {
            answer.andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SECRET_ALREADY_OPENED"));
        }

        var body = bodyOf(show(asha, secret)
                .andExpect(jsonPath("$.status").value("USED_UP"))
                .andExpect(jsonPath("$.label").value("Wi-Fi"))
                .andExpect(jsonPath("$.openedAt").value(notNullValue())));
        assertThat(Instant.parse(JsonPath.read(body, "$.openedAt")))
                .isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
    }

    @Test
    void onlyOneOfManyPeopleGetsTheSecret() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED));
        var code = codeOf(secret);

        var answers =
                IntStream.range(0, 8)
                        .mapToObj(_ -> CompletableFuture.supplyAsync(() -> openWithCode(code)))
                        .toList()
                        .stream()
                        .map(CompletableFuture::join)
                        .toList();

        assertThat(answers).filteredOn(answer -> answer.contains(LOCKED)).hasSize(1);
        assertThat(answers)
                .filteredOn(answer -> answer.contains("SECRET_ALREADY_OPENED"))
                .hasSize(7);
    }

    @Test
    void aWrongPasswordDoesNotUseItUp() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED, "password", PASSWORD));

        look(secret).andExpect(jsonPath("$.needsPassword").value(true));

        for (var password : new String[] {null, "goa2025"}) {
            open(secret, password)
                    .andExpect(status().is4xxClientError())
                    .andExpect(content().string(not(containsString(LOCKED))));
        }

        open(secret, PASSWORD).andExpect(jsonPath("$.encryptedText").value(LOCKED));
    }

    // Only one person opens it, so a website or a device would say something about this person.
    @Test
    void savesNothingAboutTheVisitor() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED));

        open(secret, null).andExpect(status().isOk());

        assertThat(jdbc.sql("SELECT count(*) FROM open_counts WHERE shared_item_id = ?")
                        .param(secret)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    // Owner

    @Test
    void theListShowsWhichSecretsAreOpenedAndNeverTheContent() throws Exception {
        var opened = share(asha, Map.of("encryptedText", LOCKED, "label", "Opened"));
        share(asha, Map.of("encryptedText", LOCKED, "label", "Waiting"));
        share(ravi, Map.of("encryptedText", LOCKED, "label", "Not for Asha"));
        open(opened, null);

        list(asha)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].length()").value(9))
                .andExpect(jsonPath("$.items[0].label").value("Waiting"))
                .andExpect(jsonPath("$.items[0].openedAt").value(nullValue()))
                .andExpect(jsonPath("$.items[1].label").value("Opened"))
                .andExpect(jsonPath("$.items[1].openedAt").value(notNullValue()))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()))
                .andExpect(content().string(not(containsString(LOCKED))));
    }

    @Test
    void deletesASecretForGood() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED));
        var code = codeOf(secret);

        remove(asha, secret).andExpect(status().isNoContent());

        show(asha, secret).andExpect(status().isNotFound());
        assertThat(openWithCode(code)).contains("SHARED_ITEM_NOT_FOUND");
    }

    @Test
    void aBlockedSecretStaysAndOpensForNobody() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED));
        sharing.block(secret, BlockReason.HARMFUL);

        remove(asha, secret)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_LOCKED"));
        show(asha, secret).andExpect(jsonPath("$.blockReason").value("HARMFUL"));
        open(secret, null).andExpect(jsonPath("$.code").value("SHARED_ITEM_BLOCKED"));
    }

    @Test
    void aLinkIsNotASecret() throws Exception {
        var link = createLink(asha);

        show(asha, link).andExpect(status().isNotFound());
        remove(asha, link).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/links/{id}", link).with(asha)).andExpect(status().isOk());
    }

    // After the end date

    @Test
    void emptiesOnlySecretsThatAreOver() throws Exception {
        var over = share(asha, Map.of("encryptedText", LOCKED, "label", "Over"));
        var waiting = share(asha, Map.of("encryptedText", LOCKED));
        endNow(over);

        open(over, null).andExpect(jsonPath("$.code").value("SHARED_ITEM_EXPIRED"));
        assertThat(savedTextOf(over)).isEqualTo(LOCKED);

        secrets.emptyExpired();

        assertThat(savedTextOf(over)).isNull();
        assertThat(savedTextOf(waiting)).isEqualTo(LOCKED);
        show(asha, over)
                .andExpect(jsonPath("$.label").value("Over"))
                .andExpect(jsonPath("$.status").value("EXPIRED"))
                .andExpect(jsonPath("$.openedAt").value(nullValue()));
    }

    @Test
    void leavesTheList30DaysAfterItWasOpenedOrExpired() throws Exception {
        var openedLongAgo = share(asha, Map.of("encryptedText", LOCKED, "label", "Opened long ago"));
        var opened = share(asha, Map.of("encryptedText", LOCKED, "label", "Opened"));
        var expiredLongAgo = share(asha, Map.of("encryptedText", LOCKED, "label", "Expired long ago"));
        var expired = share(asha, Map.of("encryptedText", LOCKED, "label", "Expired"));
        share(asha, Map.of("encryptedText", LOCKED, "label", "Waiting"));
        openedAgo(openedLongAgo, 31);
        openedAgo(opened, 29);
        expiredAgo(expiredLongAgo, 31);
        expiredAgo(expired, 29);

        secrets.deleteOld();

        assertThat(labelsOf(asha)).containsExactly("Waiting", "Expired", "Opened");
    }

    @Test
    void theJobNeverTouchesBlockedSecretsAndOtherKinds() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED));
        sharing.block(secret, BlockReason.HARMFUL);
        expiredAgo(secret, 400);
        var link = createLink(asha);
        expiredAgo(link, 400);

        secrets.deleteOld();

        show(asha, secret).andExpect(jsonPath("$.status").value("BLOCKED"));
        mvc.perform(get("/api/v1/links/{id}", link).with(asha))
                .andExpect(jsonPath("$.status").value("EXPIRED"));
    }

    @Test
    void aSecretThatEndsWhileItOpensStaysClosed() throws Exception {
        var secret = share(asha, Map.of("encryptedText", LOCKED));
        jdbc.sql("UPDATE shared_secrets SET encrypted_text = NULL WHERE shared_item_id = ?")
                .param(secret)
                .update();

        open(secret, null).andExpect(jsonPath("$.code").value("SHARED_ITEM_EXPIRED"));

        // Nobody saw it, so it must not count as opened.
        show(asha, secret).andExpect(jsonPath("$.openedAt").value(nullValue()));
    }

    // Privacy

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void neverWritesASecretOrAPasswordToTheLogs(boolean isValid, CapturedOutput output) throws Exception {
        send(asha, Map.of("encryptedText", isValid ? LOCKED : "privateSecret!", "password", "privatePassword"));

        assertThat(output).doesNotContain(LOCKED, "privateSecret", "privatePassword");
        assertThat(new CreateSecretRequest("private", "private", null, "private").toString())
                .doesNotContain("private");
    }

    private UUID createLink(TestUser user) throws Exception {
        return UUID.fromString(JsonPath.read(
                bodyOf(mvc.perform(post("/api/v1/links")
                                .with(user)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"targetUrl\": \"https://example.com\"}"))
                        .andExpect(status().isCreated())),
                "$.id"));
    }

    /** The end date is still in the future, so only the opening counts. */
    private void openedAgo(UUID secret, int days) throws Exception {
        open(secret, null).andExpect(status().isOk());
        jdbc.sql("UPDATE shared_secrets SET opened_at = now() - make_interval(days => ?) WHERE shared_item_id = ?")
                .params(days, secret)
                .update();
    }

    private void expiredAgo(UUID item, int days) {
        jdbc.sql("""
                        UPDATE shared_items
                        SET created_at = now() - make_interval(days => ? + 7),
                            expires_at = now() - make_interval(days => ?)
                        WHERE id = ?
                        """).params(days, days, item).update();
    }

    private List<String> labelsOf(TestUser user) throws Exception {
        return JsonPath.read(bodyOf(list(user)), "$.items[*].label");
    }

    private void endNow(UUID secret) {
        jdbc.sql("""
                        UPDATE shared_items
                        SET created_at = now() - interval '1 day', expires_at = now() - interval '1 second'
                        WHERE id = ?
                        """).param(secret).update();
    }

    /** Returns {@code null} when the secret is gone. */
    private String savedTextOf(UUID secret) {
        return jdbc.sql("SELECT encrypted_text FROM shared_secrets WHERE shared_item_id = ?")
                .param(secret)
                .query((row, _) -> row.getString(1))
                .list()
                .getFirst();
    }

    private UUID share(TestUser user, Map<String, ?> body) throws Exception {
        return UUID.fromString(JsonPath.read(bodyOf(send(user, body).andExpect(status().isCreated())), "$.id"));
    }

    private ResultActions send(TestUser user, Map<String, ?> body) throws Exception {
        return mvc.perform(post("/api/v1/secrets")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions list(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/secrets").with(user));
    }

    private ResultActions show(TestUser user, UUID secret) throws Exception {
        return mvc.perform(get("/api/v1/secrets/{secretId}", secret).with(user));
    }

    private ResultActions remove(TestUser user, UUID secret) throws Exception {
        return mvc.perform(delete("/api/v1/secrets/{secretId}", secret).with(user));
    }

    private ResultActions look(UUID secret) throws Exception {
        return mvc.perform(get("/api/v1/shared-items/{code}", codeOf(secret)));
    }

    private ResultActions open(UUID secret, String password) throws Exception {
        return open(codeOf(secret), password);
    }

    private ResultActions open(String code, String password) throws Exception {
        return mvc.perform(post("/api/v1/shared-items/{code}/opens", code)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(password == null ? "{}" : json.writeValueAsString(Map.of("password", password))));
    }

    private String openWithCode(String code) {
        try {
            return bodyOf(open(code, null));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String codeOf(UUID secret) {
        return jdbc.sql("SELECT code FROM shared_items WHERE id = ?")
                .param(secret)
                .query(String.class)
                .single();
    }

    private static String bodyOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
