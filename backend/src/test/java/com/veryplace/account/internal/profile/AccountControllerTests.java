package com.veryplace.account.internal.profile;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Map;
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
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class})
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class AccountControllerTests {

    private static final String ME = "/api/v1/accounts/me";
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
                .containsExactlyInAnyOrderEntriesOf(Map.of("id", accountId.toString(), "name", "Asha", "email", email));
    }

    /** The page asks for this again and again, so an old answer would show a user who already logged out. */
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

        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(accountId)
                .update();

        assertLoginNeeded(getMe(session));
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

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
