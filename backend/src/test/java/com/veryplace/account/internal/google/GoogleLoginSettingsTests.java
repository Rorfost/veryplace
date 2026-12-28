package com.veryplace.account.internal.google;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/** Without the keys from Google, the app works and only this login is off. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class})
@SpringBootTest(
        webEnvironment = WebEnvironment.RANDOM_PORT,
        // A developer can have real keys in backend/.env.
        properties = {
            "GOOGLE_CLIENT_ID=",
            "GOOGLE_CLIENT_SECRET=",
            "FRONTEND_ADDRESS=http://localhost:3000",
        })
class GoogleLoginSettingsTests {

    @LocalServerPort
    int port;

    @ParameterizedTest
    @ValueSource(strings = {"", "/callback", "/callback?code=1&state=2"})
    void sendsTheUserBackToTheLoginPage(String path) throws Exception {
        assertThat(pageAfter(path)).isEqualTo("http://localhost:3000/login?error=GOOGLE_LOGIN_OFF");
    }

    @Test
    void remembersThePageThatTheUserWantedToOpen() throws Exception {
        assertThat(pageAfter("?next=%2Fnotes"))
                .isEqualTo("http://localhost:3000/login?error=GOOGLE_LOGIN_OFF&next=%2Fnotes");
    }

    private String pageAfter(String path) throws Exception {
        var address = URI.create("http://localhost:" + port + "/api/v1/auth/google" + path);

        var response =
                HttpClient.newHttpClient().send(HttpRequest.newBuilder(address).build(), BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(302);

        return response.headers().firstValue("Location").orElseThrow();
    }
}
