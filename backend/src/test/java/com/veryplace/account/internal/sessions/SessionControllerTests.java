package com.veryplace.account.internal.sessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class SessionControllerTests {

    private static final String SESSIONS = "/api/v1/sessions";
    private static final String CHROME_ON_WINDOWS =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36";
    private static final String SAFARI_ON_IPHONE =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 18_7 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Mobile/15E148 Safari/604.1";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    TestUser laptop;

    @BeforeEach
    void logInOnTheLaptop() throws Exception {
        laptop = users.createAndLogIn(CHROME_ON_WINDOWS);
    }

    @Test
    void showsWhereTheUserIsLoggedIn() throws Exception {
        users.logInAgain(laptop, SAFARI_ON_IPHONE);
        users.createAndLogIn(SAFARI_ON_IPHONE);

        var answer = showSessions(laptop)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].browser").value(contains("Chrome", "Safari")))
                .andExpect(jsonPath("$[*].system").value(contains("Windows", "iPhone")))
                .andExpect(jsonPath("$[*].current").value(contains(true, false)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(Instant.parse(JsonPath.read(answer, "$[1].lastUsedAt")))
                .isBetween(Instant.now().minus(Duration.ofMinutes(1)), Instant.now());
    }

    @Test
    void showsThisDeviceFirstAndThenTheLastUsedOnes() throws Exception {
        insertSession(laptop.id(), Duration.ofHours(5));
        insertSession(laptop.id(), Duration.ofHours(-1));
        insertSession(laptop.id(), Duration.ofHours(2));

        var answer = showSessions(laptop)
                .andExpect(jsonPath("$[*].current").value(contains(true, false, false, false)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var others = JsonPath.<List<String>>read(answer, "$[1:].lastUsedAt").stream()
                .map(Instant::parse)
                .toList();
        assertThat(others).isSortedAccordingTo(Comparator.reverseOrder());
    }

    /** Whoever knows the ID in the cookie is logged in. */
    @Test
    void neverShowsTheSecretIdOfALogin() throws Exception {
        var phone = users.logInAgain(laptop, SAFARI_ON_IPHONE);

        var answer = showSessions(laptop)
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(answer).doesNotContain(secretId(laptop), secretId(phone));
    }

    @Test
    void savesOnlyTheNamesOfTheBrowserAndTheSystem() {
        var saved = jdbc.sql("""
                        SELECT a.attribute_bytes FROM spring_session_attributes a
                        JOIN spring_session s ON s.primary_id = a.session_primary_id
                        WHERE s.principal_name = ?
                        """).param(laptop.id().toString()).query(byte[].class).list().stream()
                .map(bytes -> new String(bytes, StandardCharsets.ISO_8859_1))
                .toList();

        // Look for the version only next to the name, because a random ID can contain "143" too.
        assertThat(saved).hasSize(3).noneMatch(text -> text.contains("Mozilla") || text.matches("(?s).*Chrome.?143.*"));
    }

    // People who logged in before we saved the browser.
    @Test
    void showsAnUnknownDevice() throws Exception {
        insertSession(laptop.id(), Duration.ofHours(1));

        showSessions(laptop)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].browser").isEmpty())
                .andExpect(jsonPath("$[1].system").isEmpty());
    }

    @Test
    void leavesOutALoginThatHasExpired() throws Exception {
        insertSession(laptop.id(), Duration.ofDays(2));

        showSessions(laptop).andExpect(jsonPath("$", hasSize(1)));
    }

    // Log out

    @Test
    void logsOutOneDevice() throws Exception {
        var phone = users.logInAgain(laptop, SAFARI_ON_IPHONE);
        var tablet = users.logInAgain(laptop, SAFARI_ON_IPHONE);
        var phoneId = JsonPath.<String>read(
                showSessions(phone).andReturn().getResponse().getContentAsString(), "$[0].id");

        mvc.perform(delete(SESSIONS + "/" + phoneId).with(laptop)).andExpect(status().isNoContent());

        assertThat(isLoggedIn(phone)).isFalse();
        assertThat(isLoggedIn(tablet)).isTrue();
        assertThat(isLoggedIn(laptop)).isTrue();

        mvc.perform(delete(SESSIONS + "/" + phoneId).with(laptop))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SESSION_NOT_FOUND"));
    }

    @Test
    void logsOutAllOtherDevices() throws Exception {
        var phone = users.logInAgain(laptop, SAFARI_ON_IPHONE);
        var tablet = users.logInAgain(laptop, SAFARI_ON_IPHONE);
        var someoneElse = users.createAndLogIn(SAFARI_ON_IPHONE);

        mvc.perform(delete(SESSIONS + "/others").with(laptop)).andExpect(status().isNoContent());

        assertThat(isLoggedIn(phone)).isFalse();
        assertThat(isLoggedIn(tablet)).isFalse();
        assertThat(isLoggedIn(laptop)).isTrue();
        assertThat(isLoggedIn(someoneElse)).isTrue();

        // Nothing is left, and that is fine.
        mvc.perform(delete(SESSIONS + "/others").with(laptop)).andExpect(status().isNoContent());
    }

    // Helpers

    private ResultActions showSessions(TestUser user) throws Exception {
        return mvc.perform(get(SESSIONS).with(user));
    }

    private boolean isLoggedIn(TestUser user) throws Exception {
        return showSessions(user).andReturn().getResponse().getStatus() == 200;
    }

    private void insertSession(UUID accountId, Duration sinceLastUse) {
        var id = UUID.randomUUID().toString();
        var lastUse = Instant.now().minus(sinceLastUse);
        var oneDay = Duration.ofDays(1);

        jdbc.sql("INSERT INTO spring_session VALUES (?, ?, 0, ?, ?, ?, ?)")
                .params(
                        id,
                        UUID.randomUUID().toString(),
                        lastUse.toEpochMilli(),
                        oneDay.toSeconds(),
                        lastUse.plus(oneDay).toEpochMilli(),
                        accountId.toString())
                .update();
    }

    private static String secretId(TestUser user) {
        return new String(Base64.getDecoder().decode(user.session().getValue()), StandardCharsets.UTF_8);
    }
}
