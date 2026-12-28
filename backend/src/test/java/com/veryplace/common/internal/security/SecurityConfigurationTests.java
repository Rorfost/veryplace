package com.veryplace.common.internal.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.LoginSessions;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.OncePerRequestFilter;

/** Uses a real server, because simulated requests skip the firewall, the error page and the session cookie. */
@Import({
    TestcontainersConfiguration.class,
    SecurityConfigurationTests.TestController.class,
    SecurityConfigurationTests.TestLoginConfiguration.class
})
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class SecurityConfigurationTests {

    private static final String SESSION_COOKIE = "__Host-session";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionOperations transactions;

    @Autowired
    ObjectProvider<UserDetailsService> userDetailsServices;

    @Test
    void hasNoDefaultUser() {
        assertThat(userDetailsServices.stream()).isEmpty();
    }

    @Test
    void healthIsPublicAndHidesDetails() throws Exception {
        var response = get("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"UP\"").doesNotContain("components");
    }

    // The team opens these addresses while it is logged in. The database can be the problem that it looks for.
    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/health", "/api/v1/health/services"})
    void showsTheHealthWhileNobodyCanReadTheLogins(String path) throws Exception {
        var session = login();

        var response = transactions.execute(_ -> {
            jdbc.sql("LOCK TABLE spring_session IN ACCESS EXCLUSIVE MODE").update();

            return assertTimeoutPreemptively(Duration.ofSeconds(10), () -> get(path, "Cookie", session));
        });

        assertThat(response.statusCode()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/unknown",
                "/actuator",
                "/login",
                "/logout",
                "/error",
                "/api/v1/auth/signup",
                "/api/v1/auth/unknown"
            })
    void asksForLoginEverywhereElse(String path) throws Exception {
        var response = get(path);

        assertProblem(response, 401, "UNAUTHORIZED", path);
        // This header would open a password popup in the browser.
        assertThat(response.headers().firstValue("WWW-Authenticate")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api//v1", "/api/v1;x=1"})
    void explainsAStrangeAddress(String path) throws Exception {
        assertProblem(get(path), 400, "BAD_REQUEST", path);
    }

    @Test
    void answersEvenWhenTheAddressCannotBeRepeated() throws Exception {
        var response = get("//");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo("BAD_REQUEST");
    }

    @Test
    void hidesACrashOutsideOurControllers(CapturedOutput output) throws Exception {
        var session = login();

        var response = get("/test/broken-filter", "Cookie", session);

        assertProblem(response, 500, "INTERNAL_SERVER_ERROR", "/test/broken-filter");
        assertThat(response.body()).doesNotContain("secret-detail");

        String errorId = JsonPath.read(response.body(), "$.errorId");
        assertThat(output).contains(errorId);
    }

    @Test
    void refusesAChangeWithoutTheCsrfToken() throws Exception {
        var session = login();

        assertProblem(post("/test/notes", "Cookie", session), 403, "FORBIDDEN", "/test/notes");
    }

    @Test
    void acceptsAChangeWithTheCsrfToken() throws Exception {
        var session = login();
        var csrf = cookie(get("/test/notes", "Cookie", session), CSRF_COOKIE);
        var token = csrf.substring(csrf.indexOf('=') + 1);

        var response = post("/test/notes", "Cookie", session + "; " + csrf, "X-XSRF-TOKEN", token);

        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    void givesAVisitorTheFirstCsrfToken() throws Exception {
        var response = get("/api/v1/csrf-token");
        var csrf = cookie(response, CSRF_COOKIE);
        var token = csrf.substring(csrf.indexOf('=') + 1);

        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(response.body()).isEmpty();

        // The answer is "not valid" and not "forbidden", so the token was accepted.
        var signUp = post("/api/v1/auth/signup", "Cookie", csrf, "X-XSRF-TOKEN", token);
        assertThat(signUp.statusCode()).isNotEqualTo(403);
    }

    @Test
    void keepsAnAddressLockedWhenItIsNotInThePublicList() throws Exception {
        var csrf = cookie(get("/api/v1/csrf-token"), CSRF_COOKIE);
        var token = csrf.substring(csrf.indexOf('=') + 1);

        var response = post("/api/v1/auth/unknown", "Cookie", csrf, "X-XSRF-TOKEN", token);

        assertProblem(response, 401, "UNAUTHORIZED", "/api/v1/auth/unknown");
    }

    // Finds a wrong or old address in the list. ApiContractTests keeps the contract the same as the code.
    @Test
    void makesOnlyRealAddressesPublic() throws Exception {
        Map<String, Map<String, Object>> addresses =
                JsonPath.read(Files.readString(Path.of("openapi.json")), "$.paths");

        assertThat(SecurityConfiguration.PUBLIC_POST_ADDRESSES)
                .allSatisfy(address -> assertThat(addresses.get(address)).containsKey("post"));
        assertThat(SecurityConfiguration.PUBLIC_GET_ADDRESSES)
                .allSatisfy(address -> assertThat(addresses.get(address)).containsKey("get"));
    }

    @Test
    void believesNobodyAboutTheirAddressByDefault() throws Exception {
        var response = get("/test/address", "Cookie", login(), "X-Forwarded-For", "203.0.113.5");

        assertThat(response.body()).isEqualTo("127.0.0.1");
    }

    @Test
    void refusesOtherWebsites() throws Exception {
        var session = login();
        var origin = "https://other-website.example";

        var read = get("/test/notes", "Cookie", session, "Origin", origin);
        var preflight = send(
                "OPTIONS",
                "/test/notes",
                "Origin",
                origin,
                "Access-Control-Request-Method",
                "POST",
                "Access-Control-Request-Headers",
                "X-XSRF-TOKEN");

        assertThat(read.headers().map()).doesNotContainKey("access-control-allow-origin");
        assertThat(preflight.headers().map()).doesNotContainKey("access-control-allow-origin");
    }

    @Test
    void protectsTheSessionCookie() throws Exception {
        var cookie = setCookie(post("/test/login?user=" + UUID.randomUUID()), SESSION_COOKIE);

        assertThat(cookie).contains("; Path=/", "; HttpOnly", "; Secure", "; SameSite=Lax");
        // Without an end date, the browser removes the cookie when it closes.
        assertThat(cookie).doesNotContain("Max-Age", "Expires", "Domain");
    }

    @Test
    void letsOnlyOurFrontendReadTheCsrfCookie() throws Exception {
        var cookie = setCookie(get("/actuator/health"), CSRF_COOKIE);

        assertThat(cookie).contains("; Path=/", "; Secure", "; SameSite=Lax").doesNotContain("HttpOnly", "Domain");
    }

    @Test
    void sendsSafeHeaders() throws Exception {
        var headers = get("/api/v1/unknown").headers();

        assertThat(headers.firstValue("Cache-Control"))
                .hasValueSatisfying(value -> assertThat(value).contains("no-store"));
        assertThat(headers.firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(headers.firstValue("X-Frame-Options")).contains("DENY");
        assertThat(headers.firstValue("Content-Security-Policy"))
                .contains("default-src 'none'; frame-ancestors 'none'");
    }

    @Test
    void createsNoSessionForVisitors() throws Exception {
        int before = countSessions();

        var responses = List.of(get("/actuator/health"), get("/api/v1/unknown"), post("/api/v1/unknown"));

        assertThat(countSessions()).isEqualTo(before);
        assertThat(responses)
                .allSatisfy(response -> assertThat(response.headers().allValues("Set-Cookie"))
                        .noneMatch(cookie -> cookie.startsWith(SESSION_COOKIE)));
    }

    @Test
    void keepsTheSessionInTheDatabaseForOneDayWithoutUse() throws Exception {
        var user = UUID.randomUUID().toString();
        var session = login(user);

        assertThat(get("/test/notes", "Cookie", session).statusCode()).isEqualTo(200);

        var seconds = jdbc.sql("SELECT max_inactive_interval FROM spring_session WHERE principal_name = ?")
                .param(user)
                .query(Integer.class)
                .single();

        assertThat(seconds).isEqualTo(24 * 60 * 60);
    }

    @Test
    void endsTheSessionAtOnceWhenItIsDeleted() throws Exception {
        var user = UUID.randomUUID().toString();
        var session = login(user);

        jdbc.sql("DELETE FROM spring_session WHERE principal_name = ?")
                .param(user)
                .update();

        assertThat(get("/test/notes", "Cookie", session).statusCode()).isEqualTo(401);
    }

    private String login() throws Exception {
        return login(UUID.randomUUID().toString());
    }

    private String login(String user) throws Exception {
        return cookie(post("/test/login?user=" + user), SESSION_COOKIE);
    }

    private HttpResponse<String> get(String path, String... headers) throws Exception {
        return send("GET", path, headers);
    }

    private HttpResponse<String> post(String path, String... headers) throws Exception {
        return send("POST", path, headers);
    }

    private HttpResponse<String> send(String method, String path, String... headers) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .method(method, BodyPublishers.noBody());

        if (headers.length > 0) {
            request.headers(headers);
        }

        return client.send(request.build(), BodyHandlers.ofString());
    }

    private int countSessions() {
        return jdbc.sql("SELECT count(*) FROM spring_session")
                .query(Integer.class)
                .single();
    }

    private static String setCookie(HttpResponse<String> response, String name) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith(name + "="))
                .findFirst()
                .orElseThrow();
    }

    /** Only the name and value, as the browser sends them back. */
    private static String cookie(HttpResponse<String> response, String name) {
        return setCookie(response, name).split(";")[0];
    }

    private static void assertProblem(HttpResponse<String> response, int status, String code, String instance) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).contains("application/problem+json");

        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo(code);
        assertThat(JsonPath.<String>read(response.body(), "$.detail")).isNotBlank();
        assertThat(JsonPath.<String>read(response.body(), "$.instance")).isEqualTo(instance);
    }

    @RestController
    static class TestController {

        @Autowired
        LoginSessions sessions;

        @PostMapping("/test/login")
        void login(@RequestParam UUID user, HttpServletRequest request, HttpServletResponse response) {
            sessions.start(user, false, request, response);
        }

        @GetMapping("/test/address")
        String address(HttpServletRequest request) {
            return ClientAddress.of(request);
        }

        @GetMapping("/test/notes")
        void read() {}

        @PostMapping("/test/notes")
        void change() {}
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestLoginConfiguration {

        // Opens only the login of this test. Every other address uses the real rules.
        @Bean
        @Order(0)
        SecurityFilterChain testLogin(HttpSecurity http) {
            return http.securityMatcher("/test/login")
                    .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                    .csrf(csrf -> csrf.disable())
                    .build();
        }

        @Bean
        OncePerRequestFilter brokenFilter() {
            return new OncePerRequestFilter() {

                @Override
                protected boolean shouldNotFilter(HttpServletRequest request) {
                    return !request.getRequestURI().equals("/test/broken-filter");
                }

                @Override
                protected void doFilterInternal(
                        HttpServletRequest request, HttpServletResponse response, FilterChain chain) {

                    throw new IllegalStateException("secret-detail");
                }
            };
        }
    }
}
