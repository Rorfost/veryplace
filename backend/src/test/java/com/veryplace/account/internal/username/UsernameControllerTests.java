package com.veryplace.account.internal.username;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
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
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest(
        properties = {
            "veryplace.team.email=" + UsernameControllerTests.TEAM_EMAIL,
            "veryplace.support.email=" + UsernameControllerTests.SUPPORT_EMAIL
        })
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class UsernameControllerTests {

    static final String TEAM_EMAIL = "our.team@example.com";
    static final String SUPPORT_EMAIL = "our.support@example.com";

    private static final String ACCOUNT = "/api/v1/accounts/me";
    private static final String USERNAME = "/api/v1/accounts/me/username";
    private static final String AVAILABILITY = "/api/v1/username-availability";

    // New names for each test, because these tests really save them.
    private final String id = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    private final String first = "first_" + id;
    private final String second = "second_" + id;
    private final String third = "third_" + id;

    private TestUser asha;
    private TestUser ravi;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    TransactionTemplate transaction;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
    }

    // The first choice

    @Test
    void showsOnlyASuggestionBeforeTheFirstChoice() throws Exception {
        rename(asha, "Asha " + id);

        mvc.perform(get(USERNAME).with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$.username").value(nullValue()))
                .andExpect(jsonPath("$.suggestion").value("asha" + id))
                .andExpect(jsonPath("$.oldUsername").value(nullValue()))
                .andExpect(jsonPath("$.nextChangeAt").value(nullValue()));
    }

    @Test
    void savesTheFirstChoice() throws Exception {
        choose(asha, first)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(first))
                .andExpect(jsonPath("$.suggestion").value(nullValue()))
                .andExpect(jsonPath("$.oldUsername").value(nullValue()))
                .andExpect(jsonPath("$.nextChangeAt").value(nullValue()));

        mvc.perform(get(ACCOUNT).with(asha)).andExpect(jsonPath("$.username").value(first));
        mvc.perform(get(ACCOUNT).with(ravi)).andExpect(jsonPath("$.username").value(nullValue()));
    }

    @Test
    void usesSmallLettersAndRemovesTheSpacesAround() throws Exception {
        choose(asha, "  FIRST_" + id + "\u00a0")
                .andExpect(jsonPath("$.username").value(first));

        choose(ravi, "First_" + id).andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
    }

    @Test
    void refusesAWrongUsername() throws Exception {
        var wrong = List.of("", "ab", "a".repeat(31), "07raj", "_raj", "raj patel", "raj-patel", "राजपटेल", "raj\n1");

        for (var username : wrong) {
            assertNotValid(choose(asha, username));
            assertNotValid(check(asha, username));
        }

        assertNotValid(send(asha, "{}"));
        assertNotValid(send(asha, "{\"username\": null}"));
        assertNotValid(mvc.perform(get(AVAILABILITY).with(asha)));
        assertThat(usernamesOf(asha)).isEmpty();
    }

    // Suggestions

    @ParameterizedTest
    @CsvSource({
        "Raj Patel ID,                    rajpatelID",
        "José Núñez ID,                   josenunezID",
        "'  O''Brien-Smith, Jr. ID ',     obriensmithjrID",
        "42 Raj ID,                       rajID",
        "राज Raj ID,                      rajID",
    })
    void suggestsAUsernameMadeFromTheName(String name, String suggestion) throws Exception {
        rename(asha, name.replace("ID", id));

        assertThat(suggestionFor(asha)).isEqualTo(suggestion.replace("ID", id));
    }

    @Test
    void addsANumberWhenTheSuggestionIsTaken() throws Exception {
        rename(asha, "Raj " + id);
        choose(ravi, "raj" + id);

        assertThat(suggestionFor(asha)).matches("raj" + id + "[1-9][0-9]+");
    }

    @Test
    void addsANumberWhenTheSuggestionIsAnOldUsernameOfSomeoneElse() throws Exception {
        rename(asha, "Raj " + id);
        choose(ravi, "raj" + id);
        choose(ravi, second);

        assertThat(suggestionFor(asha)).matches("raj" + id + "[1-9][0-9]+");
    }

    /** The email must stay private, so the suggestion never uses it. */
    @ParameterizedTest
    @CsvSource({"राज", "42", "Support", "Ad Min", "VeryPlace Team", "Team VeryPlace", "User"})
    void suggestsAGeneralUsernameWhenTheNameHelpsNothing(String name) throws Exception {
        rename(asha, name);

        assertThat(suggestionFor(asha)).matches("user[1-9][0-9]{3,}");
    }

    /** Many people are called Raj. Only the name without a number is ours. */
    @Test
    void addsANumberWhenTheNameIsInOurExampleLinks() throws Exception {
        rename(asha, "Raj");

        assertThat(suggestionFor(asha)).matches("raj[1-9][0-9]+");
    }

    @Test
    void makesAShortSuggestionLonger() throws Exception {
        rename(asha, "Al");

        assertThat(suggestionFor(asha)).matches("al[1-9][0-9]+");
    }

    @Test
    void makesALongSuggestionShorter() throws Exception {
        rename(asha, id.replaceAll("[0-9]", "x") + " " + "a".repeat(80));

        var suggestion = suggestionFor(asha);
        assertThat(suggestion).hasSize(30);
        choose(ravi, suggestion).andExpect(status().isOk());

        var next = suggestionFor(asha);
        assertThat(next).hasSizeLessThanOrEqualTo(30).matches("[a-z]+[1-9][0-9]+");
        choose(asha, next).andExpect(status().isOk());
    }

    // Is this name free?

    @Test
    void saysIfAUsernameIsFree() throws Exception {
        assertAvailable(asha, first, true);

        choose(asha, first);

        assertAvailable(ravi, first, false);
        assertAvailable(ravi, " FIRST_" + id + " ", false);
        // The own name is not a problem for the user.
        assertAvailable(asha, first, true);
    }

    @Test
    void saysTheSameForEveryUsernameThatNobodyCanTake() throws Exception {
        choose(asha, first);
        choose(asha, second);

        var answers = Stream.of(first, second, "admin", "veryplace_team")
                .map(username -> unchecked(
                        () -> check(ravi, username).andReturn().getResponse().getContentAsString()));

        assertThat(answers).containsOnly("{\"available\":false}");
    }

    @Test
    void keepsNamesOfVeryPlaceForItself() throws Exception {
        var blocked = List.of(
                "admin",
                "ad_min",
                "admin_",
                "a_d_m_i_n",
                "ADMIN",
                "support",
                "help",
                "login",
                "veryplace",
                "very_place",
                "veryplace_team",
                "veryplacesupport",
                "team_veryplace",
                "my_very_place_team",
                "undefined");

        for (var username : blocked) {
            assertAvailable(asha, username, false);
        }

        choose(asha, "ad_min")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
        assertAvailable(asha, "administer_" + id, true);
        assertAvailable(asha, "helping_" + id, true);
    }

    /** The website shows links such as /s/raj/goa-trip as an example. */
    @Test
    void keepsTheNameInOurExampleLinks() throws Exception {
        assertAvailable(asha, "raj", false);
        assertAvailable(asha, "ra_j", false);
        choose(asha, "raj").andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));

        assertAvailable(asha, "raj_" + id, true);
    }

    @ParameterizedTest
    @ValueSource(strings = {TEAM_EMAIL, SUPPORT_EMAIL})
    void givesABlockedNameToOurOwnAccounts(String ourEmail) throws Exception {
        var ourName = "veryplace_" + id;
        assertAvailable(asha, ourName, false);

        giveEmail(asha, ourEmail);

        assertAvailable(asha, ourName, true);
        choose(asha, ourName)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(ourName));

        choose(ravi, ourName).andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
        assertAvailable(ravi, "admin_veryplace", false);
    }

    @Test
    void givesNoBlockedNameBeforeTheEmailIsConfirmed() throws Exception {
        giveEmail(asha, TEAM_EMAIL);
        jdbc.sql("UPDATE accounts SET email_verified_at = NULL WHERE id = ?")
                .param(asha.id())
                .update();

        assertAvailable(asha, "admin_veryplace", false);
    }

    // Taken names

    @Test
    void refusesTheUsernameOfSomeoneElse() throws Exception {
        choose(asha, first);

        choose(ravi, first)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"))
                .andExpect(jsonPath("$.detail").value("This username is not available. Choose another one."));

        assertThat(usernamesOf(ravi)).isEmpty();
        assertThat(usernamesOf(asha)).containsExactly(first);
    }

    @Test
    void keepsTheUsernameOfADeletedAccount() throws Exception {
        choose(asha, first);
        delete(asha);

        assertAvailable(ravi, first, false);
        choose(ravi, first).andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
    }

    /** The admin took it away. {@link com.veryplace.account.UserActions#banUsername} has its own tests. */
    @Test
    void neverSuggestsOrGivesABannedUsername() throws Exception {
        jdbc.sql("INSERT INTO banned_usernames (username, banned_at) VALUES (?, now())")
                .param("asha" + id)
                .update();
        rename(asha, "Asha " + id);

        assertAvailable(asha, "asha" + id, false);
        assertAvailable(ravi, "asha" + id, false);
        choose(asha, "asha" + id).andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
        assertThat(suggestionFor(asha)).startsWith("asha" + id.substring(0, 1)).isNotEqualTo("asha" + id);
    }

    // Changes

    @Test
    void changesTheUsernameAndKeepsTheOldOne() throws Exception {
        choose(asha, first);

        choose(asha, second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(second))
                .andExpect(jsonPath("$.oldUsername").value(first))
                .andExpect(jsonPath("$.suggestion").value(nullValue()));

        assertThat(nextChangeOf(asha))
                .isCloseTo(Instant.now().plus(30, ChronoUnit.DAYS), within(1, ChronoUnit.MINUTES));
        assertAvailable(ravi, first, false);
        choose(ravi, first).andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
    }

    /** For example a double click on "Save". */
    @Test
    void changesNothingWhenTheUsernameIsTheSame() throws Exception {
        choose(asha, first);

        choose(asha, first)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oldUsername").value(nullValue()))
                .andExpect(jsonPath("$.nextChangeAt").value(nullValue()));

        choose(asha, second);
        var nextChange = nextChangeOf(asha);

        choose(asha, second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oldUsername").value(first));
        assertThat(nextChangeOf(asha)).isEqualTo(nextChange);
    }

    @Test
    void refusesASecondNewUsernameWithin30Days() throws Exception {
        choose(asha, first);
        choose(asha, second);
        daysPass(29);

        choose(asha, third)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_CHANGED_RECENTLY"));

        assertThat(usernamesOf(asha)).containsExactly(first, second);
        assertAvailable(ravi, third, true);
    }

    @Test
    void allowsTheNextChangeAfter30Days() throws Exception {
        choose(asha, first);
        choose(asha, second);
        daysPass(30);

        mvc.perform(get(USERNAME).with(asha))
                .andExpect(jsonPath("$.username").value(second))
                .andExpect(jsonPath("$.oldUsername").value(nullValue()))
                .andExpect(jsonPath("$.nextChangeAt").value(nullValue()));

        choose(asha, third)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(third))
                .andExpect(jsonPath("$.oldUsername").value(second));

        assertThat(usernamesOf(asha)).containsExactly(first, second, third);
    }

    @Test
    void letsTheOwnerTakeTheOldUsernameBackAtAnyTime() throws Exception {
        choose(asha, first);
        choose(asha, second);
        daysPass(10);

        assertAvailable(asha, first, true);
        choose(asha, first)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(first))
                .andExpect(jsonPath("$.oldUsername").value(second));

        // The 30 days start again, because the other name is an old one now.
        assertThat(nextChangeOf(asha))
                .isCloseTo(Instant.now().plus(30, ChronoUnit.DAYS), within(1, ChronoUnit.MINUTES));
        assertAvailable(ravi, second, false);
        choose(asha, third).andExpect(jsonPath("$.code").value("USERNAME_CHANGED_RECENTLY"));

        choose(asha, second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oldUsername").value(first));
    }

    // Otherwise an old link, such as /s/raj/my-trip, could open something of a stranger.
    @Test
    void neverGivesAnOldUsernameToSomeoneElse() throws Exception {
        choose(asha, first);
        choose(asha, second);
        daysPass(10_000);

        assertAvailable(ravi, first, false);
        choose(ravi, first).andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));

        assertThat(usernamesOf(asha)).containsExactly(first, second);
    }

    @Test
    void letsTheOwnerUseAnyOldUsernameAgainAfter30Days() throws Exception {
        choose(asha, first);
        choose(asha, second);
        daysPass(30);
        choose(asha, third);

        // In the 30 days after a change, only the last one can come back.
        choose(asha, first).andExpect(jsonPath("$.code").value("USERNAME_CHANGED_RECENTLY"));
        daysPass(30);

        assertAvailable(asha, first, true);
        choose(asha, first)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(first))
                .andExpect(jsonPath("$.oldUsername").value(third));

        assertThat(usernamesOf(asha)).containsExactly(second, third, first);
    }

    // Two requests at the same moment

    @Test
    void givesOneUsernameToOnlyOneOfTwoUsersAtTheSameMoment(CapturedOutput output) throws Exception {
        var raviChooses = new CompletableFuture<ResultActions>();

        // Asha has chosen the name, but her transaction is still open. So Ravi still sees a free name.
        transaction.executeWithoutResult(_ -> {
            jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                    .params(first, asha.id())
                    .update();

            raviChooses.completeAsync(() -> unchecked(() -> choose(ravi, first)));
            await().until(this::someoneWaitsForTheDatabase);
        });

        raviChooses
                .get()
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));

        assertThat(usernamesOf(asha)).containsExactly(first);
        assertThat(usernamesOf(ravi)).isEmpty();
        assertThat(output).doesNotContain(first);
    }

    @Test
    void allowsOnlyOneNewUsernameForTwoTabsAtTheSameMoment() throws Exception {
        choose(asha, first);

        var tabs = Stream.of(second, third)
                .map(username -> CompletableFuture.supplyAsync(() -> unchecked(() -> choose(asha, username))))
                .toList();

        var statuses = tabs.stream()
                .map(tab -> tab.join().andReturn().getResponse().getStatus())
                .toList();

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        assertThat(usernamesOf(asha)).hasSize(2).contains(first);
    }

    // The second tab must look again when it gets the lock.
    @Test
    void waitsForTheChangeInAnotherTab() throws Exception {
        choose(asha, first);
        var otherTab = new CompletableFuture<ResultActions>();

        transaction.executeWithoutResult(_ -> {
            jdbc.sql("SELECT id FROM accounts WHERE id = ? FOR UPDATE")
                    .param(asha.id())
                    .query(UUID.class)
                    .single();

            otherTab.completeAsync(() -> unchecked(() -> choose(asha, third)));
            await().until(this::someoneWaitsForTheDatabase);

            jdbc.sql("UPDATE usernames SET replaced_at = now() WHERE username = ?")
                    .param(first)
                    .update();
            jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                    .params(second, asha.id())
                    .update();
        });

        otherTab.get().andExpect(jsonPath("$.code").value("USERNAME_CHANGED_RECENTLY"));
        assertThat(usernamesOf(asha)).containsExactly(first, second);
    }

    // Who may do it, and how often

    @Test
    void asksForALoginWhenTheAccountWasDeleted() throws Exception {
        delete(asha);

        mvc.perform(get(USERNAME).with(asha)).andExpect(status().isUnauthorized());
        choose(asha, first).andExpect(status().isUnauthorized());
        assertThat(usernamesOf(asha)).isEmpty();
    }

    /** Nothing in the request can point to another account. */
    @Test
    void changesOnlyTheUsernameOfTheUserWhoIsLoggedIn() throws Exception {
        choose(ravi, second);

        send(asha, """
                {"username": "%s", "accountId": "%s", "id": "%s"}
                """.formatted(first, ravi.id(), ravi.id())).andExpect(status().isOk());

        assertThat(usernamesOf(asha)).containsExactly(first);
        assertThat(usernamesOf(ravi)).containsExactly(second);
    }

    @Test
    void limitsHowManyNamesOneUserChecks() throws Exception {
        for (int i = 0; i < 100; i++) {
            check(asha, first).andExpect(status().isOk());
        }

        assertRefused(check(asha, first));
        assertAvailable(ravi, first, true);
        choose(asha, first).andExpect(status().isOk());
    }

    @Test
    void limitsHowOftenOneUserTriesToSave() throws Exception {
        for (int i = 0; i < 20; i++) {
            choose(asha, "admin").andExpect(status().isConflict());
        }

        assertRefused(choose(asha, first));
        choose(ravi, first).andExpect(status().isOk());
    }

    private static void assertRefused(ResultActions result) throws Exception {
        result.andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    private static void assertNotValid(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("username")))
                .andExpect(jsonPath("$.errors[0].message").value(matchesPattern("must .+")));
    }

    private void assertAvailable(TestUser user, String username, boolean isAvailable) throws Exception {
        check(user, username)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(isAvailable));
    }

    private ResultActions check(TestUser user, String username) throws Exception {
        return mvc.perform(get(AVAILABILITY).param("username", username).with(user));
    }

    private ResultActions choose(TestUser user, String username) throws Exception {
        return send(user, json.writeValueAsString(Map.of("username", username)));
    }

    private ResultActions send(TestUser user, String body) throws Exception {
        return mvc.perform(patch(USERNAME)
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String suggestionFor(TestUser user) throws Exception {
        return JsonPath.read(show(user), "$.suggestion");
    }

    private Instant nextChangeOf(TestUser user) throws Exception {
        return Instant.parse(JsonPath.read(show(user), "$.nextChangeAt"));
    }

    private String show(TestUser user) throws Exception {
        return mvc.perform(get(USERNAME).with(user)).andReturn().getResponse().getContentAsString();
    }

    /** The old one first. */
    private List<String> usernamesOf(TestUser user) {
        return jdbc.sql("SELECT username FROM usernames WHERE account_id = ? ORDER BY replaced_at NULLS LAST")
                .param(user.id())
                .query(String.class)
                .list();
    }

    private void daysPass(int days) {
        jdbc.sql("""
                        UPDATE usernames SET replaced_at = replaced_at - make_interval(days => ?)
                        WHERE account_id = ?
                        """).params(days, asha.id()).update();
    }

    /** Only one account can have an email, so the one of the test before gets another. */
    private void giveEmail(TestUser user, String email) {
        jdbc.sql("UPDATE accounts SET email = id || '@example.com' WHERE email = ?")
                .param(email)
                .update();
        jdbc.sql("UPDATE accounts SET email = ? WHERE id = ?")
                .params(email, user.id())
                .update();
    }

    private void rename(TestUser user, String name) {
        jdbc.sql("UPDATE accounts SET name = ? WHERE id = ?")
                .params(name, user.id())
                .update();
    }

    private void delete(TestUser user) {
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(user.id())
                .update();
    }

    private boolean someoneWaitsForTheDatabase() {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM pg_stat_activity WHERE wait_event_type = 'Lock')")
                .query(Boolean.class)
                .single();
    }

    private static <T> T unchecked(Callable<T> action) {
        try {
            return action.call();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
