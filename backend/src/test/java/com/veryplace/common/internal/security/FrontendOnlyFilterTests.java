package com.veryplace.common.internal.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.common.ClientAddress;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The setting for the real site, where everybody can reach the address of the backend. */
@Import({
    TestcontainersConfiguration.class,
    FrontendOnlyFilterTests.TestController.class,
    FrontendOnlyFilterTests.TestSecurityConfiguration.class
})
@SpringBootTest(
        webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "FRONTEND_SECRET=" + FrontendOnlyFilterTests.SECRET)
class FrontendOnlyFilterTests {

    static final String SECRET = "a-secret-only-for-these-tests-0123456789";

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/test/address",
                "/api/v1/csrf-token",
                "/api/v1/auth/login",
                "/api/v1/this/does/not/exist",
                "/actuator",
                "/error",
                // Tries to look like the health check.
                "/actuator/health/../../api/v1/csrf-token",
                "/actuator/health/%2e%2e/%2e%2e/api/v1/csrf-token",
                "/actuator/healthy"
            })
    void refusesEverybodyWithoutTheSecret(String path) throws Exception {
        var response = get(path);

        assertThat(response.statusCode()).isIn(400, 403);
        assertThat(response.body()).doesNotContain("token", "127.0.0.1");
        assertThat(response.headers().map()).doesNotContainKey("set-cookie");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "wrong", SECRET + "0", "a-secret-only-for-these-tests-012345678"})
    void refusesAWrongSecret(String secret) throws Exception {
        assertThat(get("/test/address", "X-Frontend-Secret", secret).statusCode())
                .isEqualTo(403);
    }

    @Test
    void letsOurWebsiteIn() throws Exception {
        var response = get("/api/v1/csrf-token", "X-Frontend-Secret", SECRET);

        assertThat(response.statusCode()).isEqualTo(204);
    }

    @Test
    void theHostCanAskIfTheServerIsHealthy() throws Exception {
        assertThat(get("/actuator/health").statusCode()).isEqualTo(200);
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "203.0.113.5 | 203.0.113.5",
                "2001:db8:1:2::1 | 2001:db8:1:2:0:0:0:0/64",
                // The website writes the first address. The servers between it and us add theirs after it.
                "203.0.113.5, 198.51.100.9, 10.0.0.2 | 203.0.113.5",
                "203.0.113.5,198.51.100.9 | 203.0.113.5",
            })
    void believesTheAddressThatOurWebsiteSends(String header, String expected) throws Exception {
        var response = get("/test/address", "X-Frontend-Secret", SECRET, "X-Forwarded-For", header);

        assertThat(response.body()).isEqualTo(expected);
    }

    @Test
    void usesTheConnectionWhenTheWebsiteSendsNoAddress() throws Exception {
        assertThat(get("/test/address", "X-Frontend-Secret", SECRET).body()).isEqualTo("127.0.0.1");
        assertThat(get("/test/address", "X-Frontend-Secret", SECRET, "X-Forwarded-For", " ")
                        .body())
                .isEqualTo("127.0.0.1");
    }

    private HttpResponse<String> get(String path, String... headers) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));

        if (headers.length > 0) {
            request.headers(headers);
        }

        return client.send(request.build(), BodyHandlers.ofString());
    }

    @RestController
    static class TestController {

        @GetMapping("/test/address")
        String address(HttpServletRequest request) {
            return ClientAddress.of(request);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestSecurityConfiguration {

        // Opens only the address of this test. Every other address uses the real rules.
        @Bean
        @Order(0)
        SecurityFilterChain testAddress(HttpSecurity http) {
            return http.securityMatcher("/test/address")
                    .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                    .build();
        }
    }
}
