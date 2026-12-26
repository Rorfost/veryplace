package com.veryplace.sharing.internal.links;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.ApiException;
import com.veryplace.sharing.Device;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.internal.persistence.ShortLinkRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class LinkControllerTests {

    private static final String WEBSITE = "https://example.com/goa-trip?day=2";
    private static final Visitor VISITOR = new Visitor("192.0.2.1", null, Device.PHONE, false);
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
    ShortLinkRepository links;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
    }

    @Test
    void createsALinkForTheUserWhoIsLoggedIn() throws Exception {
        create(asha, WEBSITE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(11))
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.shortUrl").value(matchesPattern("http://localhost:3000/s/[2-9b-z]{8}")))
                .andExpect(jsonPath("$.targetUrl").value(WEBSITE))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.openCount").value(0))
                .andExpect(jsonPath("$.expiresAt").value(nullValue()))
                .andExpect(jsonPath("$.hasPassword").value(false))
                .andExpect(jsonPath("$.maxOpens").value(nullValue()))
                .andExpect(jsonPath("$.createdAt").value(matchesPattern(".+Z")));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat(link)
                        .containsEntry("kind", "LINK")
                        .containsEntry("target_url", WEBSITE)
                        .containsEntry("expires_at", null)
                        .containsEntry("password_hash", null)
                        .containsEntry("max_opens", null));

        assertThat(linksOf(ravi)).isEmpty();
    }

    @Test
    void theShortAddressEndsWithTheSavedCode() throws Exception {
        create(asha, WEBSITE)
                .andExpect(jsonPath("$.shortUrl")
                        .value("http://localhost:3000/s/"
                                + linksOf(asha).getFirst().get("code")));
    }

    @Test
    void savesTheCleanedAddress() throws Exception {
        create(asha, "\u00a0 Example.com/my trip ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetUrl").value("https://example.com/my%20trip"));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat(link).containsEntry("target_url", "https://example.com/my%20trip"));
    }

    @Test
    void theSameAddressTwiceGivesTwoLinks() throws Exception {
        create(asha, WEBSITE).andExpect(status().isCreated());
        create(asha, WEBSITE).andExpect(status().isCreated());

        assertThat(linksOf(asha))
                .extracting(link -> link.get("code"))
                .hasSize(2)
                .doesNotHaveDuplicates();
    }

    @Test
    void createsALinkWithAnOwnName() throws Exception {
        var username = chooseUsername(asha);

        create(asha, WEBSITE, " My-Trip\u00a0")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:3000/s/" + username + "/my-trip"));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat(link).containsEntry("name", "my-trip"));
    }

    @Test
    void refusesANameThatTheUserAlreadyUses() throws Exception {
        chooseUsername(asha);
        create(asha, WEBSITE, "my-trip").andExpect(status().isCreated());

        create(asha, "https://example.com/other", "MY-TRIP")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SHARE_NAME_TAKEN"))
                .andExpect(jsonPath("$.detail").value("You already use this name. Choose another one."));

        assertThat(linksOf(asha)).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-trip", "trip-", "my trip", "my/trip", "..", "यात्रा", "trip\n1", "%20"})
    void refusesAWrongName(String name) throws Exception {
        assertRefused(create(asha, WEBSITE, name), "VALIDATION_FAILED")
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void aNameNeedsAUsername() throws Exception {
        create(asha, WEBSITE, "my-trip")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("USERNAME_NEEDED"));

        assertThat(linksOf(asha)).isEmpty();
    }

    @Test
    void createsALinkWithAnEndDate() throws Exception {
        createUntil(asha, IN_7_DAYS.toString())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").value(IN_7_DAYS.toString()));

        assertThat(endDateOfTheLinkOf(asha)).isEqualTo(IN_7_DAYS);
    }

    @Test
    void understandsAnEndDateFromAnotherTimeZone() throws Exception {
        // Not toString(), because it leaves out the seconds when they are 0, and then the time is not valid.
        var timeInIndia =
                IN_7_DAYS.atOffset(ZoneOffset.ofHoursMinutes(5, 30)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        createUntil(asha, timeInIndia)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").value(IN_7_DAYS.toString()));

        assertThat(endDateOfTheLinkOf(asha)).isEqualTo(IN_7_DAYS);
    }

    @Test
    void refusesAnEndDateInThePastOrTooFarAway() throws Exception {
        // JavaScript counts in milliseconds. We read a number as seconds, so it is thousands of years away.
        var milliseconds = Long.toString(IN_7_DAYS.toEpochMilli());

        for (var date :
                List.of("2020-01-01T00:00:00Z", "2126-01-01T00:00:00Z", "+999999999-12-31T23:59:59Z", milliseconds)) {
            assertRefused(createUntil(asha, date), "INVALID_END_DATE")
                    .andExpect(
                            jsonPath("$.detail").value("Choose an end date between 1 minute and 10 years from now."));
        }

        assertThat(linksOf(asha)).isEmpty();
    }

    // Without an error, the user would think that the link ends some day.
    @ParameterizedTest
    @ValueSource(
            strings = {
                "\"\"",
                "\" \"",
                "\"tomorrow\"",
                "\"2027-01-01\"",
                "\"2027-01-01T10:00:00\"",
                "\"2027-02-30T10:00:00Z\"",
                "true",
                "{}"
            })
    void refusesAnEndDateThatIsNotADateWithATime(String expiresAt) throws Exception {
        var body = "{\"targetUrl\": \"%s\", \"expiresAt\": %s}".formatted(WEBSITE, expiresAt);

        assertRefused(send(asha, body), "VALIDATION_FAILED")
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("expiresAt"));

        assertThat(linksOf(asha)).isEmpty();
    }

    @Test
    void createsALinkWithALimitForOpens() throws Exception {
        createWithLimit(asha, "10")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maxOpens").value(10));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat(link).containsEntry("max_opens", 10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "1000001"})
    void refusesALimitThatIsTooSmallOrTooLarge(String maxOpens) throws Exception {
        assertRefused(createWithLimit(asha, maxOpens), "INVALID_OPEN_LIMIT")
                .andExpect(jsonPath("$.detail").value("Choose a limit between 1 and 1,000,000 opens."));

        assertThat(linksOf(asha)).isEmpty();
    }

    // Without an error, the link would have another limit than the user wanted, or none.
    @ParameterizedTest
    @ValueSource(strings = {"\"\"", "\"10\"", "\"many\"", "2.5", "99999999999", "true", "[5]", "{}"})
    void refusesALimitThatIsNotAWholeNumber(String maxOpens) throws Exception {
        assertRefused(createWithLimit(asha, maxOpens), "VALIDATION_FAILED")
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("maxOpens"));

        assertThat(linksOf(asha)).isEmpty();
    }

    @Test
    void createsALinkWithAPasswordThatNobodyCanRead(CapturedOutput output) throws Exception {
        createWithPassword(asha, "goa2026")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hasPassword").value(true))
                .andExpect(content().string(not(containsString("goa2026"))));

        assertThat(linksOf(asha))
                .singleElement()
                .satisfies(link -> assertThat((String) link.get("password_hash"))
                        .startsWith("{bcrypt}")
                        .doesNotContain("goa2026"));

        assertThat(output).doesNotContain("goa2026");
    }

    @Test
    void savesThePasswordExactlyAsTyped() throws Exception {
        createWithPassword(asha, " गोवा 26 ").andExpect(status().isCreated());

        var link = (UUID) linksOf(asha).getFirst().get("id");

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> sharing.open(link, "गोवा 26", VISITOR, () -> "website"));
        assertThatNoException().isThrownBy(() -> sharing.open(link, " गोवा 26 ", VISITOR, () -> "website"));
    }

    @Test
    void refusesAPasswordThatIsTooShortOrTooLong() throws Exception {
        // One Hindi letter needs 3 bytes, so 25 of them are more than 72 bytes.
        var messages = Map.of(
                "",
                "must have at least 6 characters",
                "12345",
                "must have at least 6 characters",
                "a".repeat(73),
                "is too long",
                "क".repeat(25),
                "is too long");

        for (var password : messages.keySet()) {
            assertRefused(createWithPassword(asha, password), "VALIDATION_FAILED")
                    .andExpect(jsonPath("$.errors.length()").value(1))
                    .andExpect(jsonPath("$.errors[0].field").value("password"))
                    .andExpect(jsonPath("$.errors[0].message").value(messages.get(password)));
        }

        assertThat(linksOf(asha)).isEmpty();
    }

    @Test
    void refusesAnAddressThatIsNotAWebsite() throws Exception {
        assertRefused(create(asha, "javascript:alert(1)"), "INVALID_LINK_TARGET");
        assertRefused(create(asha, "https://example.com/" + "a".repeat(2048)), "LINK_TARGET_TOO_LONG");

        assertThat(linksOf(asha)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"targetUrl\": null}", "{\"targetUrl\": \" \"}"})
    void needsAnAddress(String body) throws Exception {
        assertRefused(send(asha, body), "VALIDATION_FAILED");
    }

    @Test
    void savesNothingWhenHalfOfItFails() throws Exception {
        doThrow(new IllegalStateException("Expected by the test")).when(links).save(any());

        create(asha, WEBSITE).andExpect(status().isInternalServerError());

        assertThat(jdbc.sql("SELECT count(*) FROM shared_items WHERE account_id = ?")
                        .param(asha.id())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void aNewAccountCanCreate20LinksOnTheFirstDay() throws Exception {
        for (int i = 0; i < 20; i++) {
            create(asha, WEBSITE).andExpect(status().isCreated());
        }

        create(asha, WEBSITE)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("NEW_ACCOUNT_LIMIT"))
                .andExpect(
                        jsonPath("$.detail")
                                .value(
                                        "New accounts can share 20 things in the first 24 hours. After that, you can share more."));

        assertThat(linksOf(asha)).hasSize(20);
    }

    @Test
    void oneUserCanCreate100LinksInOneHour() throws Exception {
        jdbc.sql("UPDATE accounts SET created_at = now() - interval '2 days' WHERE id = ?")
                .param(asha.id())
                .update();

        for (int i = 0; i < 100; i++) {
            create(asha, WEBSITE).andExpect(status().isCreated());
        }

        create(asha, WEBSITE).andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        assertThat(linksOf(asha)).hasSize(100);

        create(ravi, WEBSITE).andExpect(status().isCreated());
    }

    private static ResultActions assertRefused(ResultActions answer, String code) throws Exception {
        return answer.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));
    }

    private String chooseUsername(TestUser user) throws Exception {
        var username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        mvc.perform(patch("/api/v1/accounts/me/username")
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", username))))
                .andExpect(status().isOk());

        return username;
    }

    private ResultActions create(TestUser user, String targetUrl) throws Exception {
        return send(user, json.writeValueAsString(Map.of("targetUrl", targetUrl)));
    }

    private ResultActions create(TestUser user, String targetUrl, String name) throws Exception {
        return send(user, json.writeValueAsString(Map.of("targetUrl", targetUrl, "name", name)));
    }

    private ResultActions createUntil(TestUser user, String expiresAt) throws Exception {
        return send(user, json.writeValueAsString(Map.of("targetUrl", WEBSITE, "expiresAt", expiresAt)));
    }

    private ResultActions createWithPassword(TestUser user, String password) throws Exception {
        return send(user, json.writeValueAsString(Map.of("targetUrl", WEBSITE, "password", password)));
    }

    private ResultActions createWithLimit(TestUser user, String maxOpens) throws Exception {
        return send(user, "{\"targetUrl\": \"%s\", \"maxOpens\": %s}".formatted(WEBSITE, maxOpens));
    }

    private ResultActions send(TestUser user, String body) throws Exception {
        return mvc.perform(post("/api/v1/links")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Instant endDateOfTheLinkOf(TestUser user) {
        return jdbc.sql("SELECT expires_at FROM shared_items WHERE account_id = ?")
                .param(user.id())
                .query(Instant.class)
                .single();
    }

    private List<Map<String, Object>> linksOf(TestUser user) {
        return jdbc.sql("""
                        SELECT * FROM shared_items JOIN short_links ON shared_item_id = id
                        WHERE account_id = ?
                        """).param(user.id()).query().listOfRows();
    }
}
