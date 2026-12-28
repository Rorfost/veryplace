package com.veryplace.account.internal.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Uses a real server, because simulated requests skip the session cookie. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, FileStorageTestConfiguration.class})
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class AccountControllerTests {

    private static final String ME = "/api/v1/accounts/me";
    private static final String NEW_NAME = "{\"name\": \"New name\"}";
    private static final String PASSWORD = "correct horse battery";
    private static final String CSRF_TOKEN = "11111111-1111-1111-1111-111111111111";

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void showsTheAccountOfTheUserAndNothingSecret() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        createAccount("Someone else", newEmail());

        var response = getMe(logIn(email));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<Map<String, Object>>read(response.body(), "$"))
                .containsOnly(
                        entry("id", accountId.toString()),
                        entry("name", "Asha"),
                        entry("email", email),
                        entry("username", null),
                        entry("hasPassword", true),
                        entry("photoUrl", null),
                        entry("photosEnabled", true),
                        entry("hasGooglePhoto", false),
                        entry("isAdmin", false));
    }

    /** The page asks for this again and again, so an old answer would show a user who already logged out. */
    @Test
    void saysWhenTheUserOnlyLogsInWithGoogle() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        var session = logIn(email);
        jdbc.sql("UPDATE accounts SET password_hash = NULL WHERE id = ?")
                .param(accountId)
                .update();

        assertThat(JsonPath.<Boolean>read(getMe(session).body(), "$.hasPassword"))
                .isFalse();
    }

    @Test
    void remembersOnlyTheLastDayOfAVisit() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        jdbc.sql("UPDATE accounts SET last_active_on = '2026-01-01', updated_at = '2026-01-01' WHERE id = ?")
                .param(accountId)
                .update();

        getMe(logIn(email));

        assertThat(jdbc.sql("SELECT last_active_on, updated_at < '2026-01-02' AS unchanged FROM accounts WHERE id = ?")
                        .param(accountId)
                        .query()
                        .singleRow())
                .containsEntry("last_active_on", Date.valueOf(LocalDate.now(ZoneOffset.UTC)))
                .containsEntry("unchanged", true);
    }

    @Test
    void letsNobodyKeepTheAnswer() throws Exception {
        var email = newEmail();
        createAccount("Asha", email);

        var response = getMe(logIn(email));

        assertThat(response.headers().firstValue("Cache-Control"))
                .hasValueSatisfying(value -> assertThat(value).contains("no-store"));
    }

    @Test
    void asksForALogin() throws Exception {
        assertLoginNeeded(getMe(""));
        assertLoginNeeded(getMe("__Host-session=unknown"));
    }

    @Test
    void asksForALoginWhenTheAccountWasDeleted() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        var session = logIn(email);

        delete(accountId);

        assertLoginNeeded(getMe(session));
    }

    @Test
    void changesTheName() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        var session = logIn(email);
        var otherDevice = logIn(email);

        var response = changeMe(session, """
                {"name": "Asha Rao"}
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<Map<String, Object>>read(response.body(), "$"))
                .containsOnly(
                        entry("id", accountId.toString()),
                        entry("name", "Asha Rao"),
                        entry("email", email),
                        entry("username", null),
                        entry("hasPassword", true),
                        entry("photoUrl", null),
                        entry("photosEnabled", true),
                        entry("hasGooglePhoto", false),
                        entry("isAdmin", false));
        assertThat(JsonPath.<String>read(getMe(otherDevice).body(), "$.name")).isEqualTo("Asha Rao");
    }

    @Test
    void removesTheSpacesAroundTheName() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);

        // The last one is a special space that copied text often has.
        changeMe(logIn(email), """
                {"name": "  Asha  Rao \u00a0"}
                """);

        assertThat(nameOf(accountId)).isEqualTo("Asha  Rao");
    }

    @Test
    void acceptsTheLongestName() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        var longName = "न".repeat(100);

        var response = changeMe(logIn(email), """
                {"name": "%s"}
                """.formatted(longName));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(nameOf(accountId)).isEqualTo(longName);
    }

    @Test
    void refusesAWrongNameAndKeepsTheOldOne() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        var session = logIn(email);

        var wrongBodies = List.of(
                "{}",
                "{\"name\": null}",
                "{\"name\": \"   \"}",
                "{\"name\": \"\\u00a0\"}",
                "{\"name\": \"%s\"}".formatted("a".repeat(101)),
                "{\"name\": \"Asha\\r\\nBcc: someone\"}",
                "{\"name\": \"Asha\\u0000\"}");

        for (var body : wrongBodies) {
            var response = changeMe(session, body);

            assertThat(response.statusCode()).as(body).isEqualTo(400);
            assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo("VALIDATION_FAILED");
            assertThat(JsonPath.<List<String>>read(response.body(), "$.errors[*].field"))
                    .as(body)
                    .containsExactly("name");
        }

        assertThat(nameOf(accountId)).isEqualTo("Asha");
    }

    /** The account always comes from the login. Nothing in the request can point to another one. */
    @Test
    void changesOnlyTheNameOfTheUserWhoIsLoggedIn() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        var otherId = createAccount("Someone else", newEmail());
        var before = accountWithoutName(accountId);
        var otherBefore = account(otherId);

        var response = changeMe(logIn(email), """
                {
                    "name": "New name",
                    "id": "%s",
                    "email": "new@example.com",
                    "passwordHash": "x",
                    "emailVerifiedAt": null,
                    "deletedAt": "2026-01-01T00:00:00Z"
                }
                """.formatted(otherId));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(nameOf(accountId)).isEqualTo("New name");
        assertThat(accountWithoutName(accountId)).isEqualTo(before);
        assertThat(account(otherId)).isEqualTo(otherBefore);
    }

    @Test
    void doesNotChangeADeletedAccount() throws Exception {
        var email = newEmail();
        var accountId = createAccount("Asha", email);
        var session = logIn(email);
        delete(accountId);

        assertLoginNeeded(changeMe(session, NEW_NAME));

        assertThat(nameOf(accountId)).isEqualTo("Asha");
    }

    private static void assertLoginNeeded(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo("UNAUTHORIZED");
        assertThat(JsonPath.<String>read(response.body(), "$.instance")).isEqualTo(ME);
    }

    private static String newEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private UUID createAccount(String name, String email) {
        return jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, ?, ?, now()) RETURNING id
                        """)
                .params(email, name, passwordEncoder.encode(PASSWORD))
                .query(UUID.class)
                .single();
    }

    private void delete(UUID accountId) {
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(accountId)
                .update();
    }

    private Map<String, Object> account(UUID accountId) {
        return jdbc.sql("SELECT * FROM accounts WHERE id = ?")
                .param(accountId)
                .query()
                .singleRow();
    }

    private Object nameOf(UUID accountId) {
        return account(accountId).get("name");
    }

    /** Everything that a new name must not touch. */
    private Map<String, Object> accountWithoutName(UUID accountId) {
        var account = account(accountId);
        account.keySet().removeAll(Set.of("name", "updated_at", "last_active_on"));

        return account;
    }

    /** Returns the session cookie. */
    private String logIn(String email) throws Exception {
        var request = HttpRequest.newBuilder(uri("/api/v1/auth/login"))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                .header("Cookie", "XSRF-TOKEN=" + CSRF_TOKEN)
                .POST(BodyPublishers.ofString("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, PASSWORD)));

        return client.send(request.build(), BodyHandlers.ofString()).headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith("__Host-session="))
                .findFirst()
                .orElseThrow()
                .split(";")[0];
    }

    private HttpResponse<String> getMe(String cookie) throws Exception {
        return client.send(
                HttpRequest.newBuilder(uri(ME)).header("Cookie", cookie).build(), BodyHandlers.ofString());
    }

    private HttpResponse<String> changeMe(String cookie, String body) throws Exception {
        return client.send(
                HttpRequest.newBuilder(uri(ME))
                        .header("Content-Type", "application/json")
                        .header("X-XSRF-TOKEN", CSRF_TOKEN)
                        .header("Cookie", "XSRF-TOKEN=" + CSRF_TOKEN + "; " + cookie)
                        .method("PATCH", BodyPublishers.ofString(body))
                        .build(),
                BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
