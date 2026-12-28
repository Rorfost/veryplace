package com.veryplace.bookmarks.internal.website;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.zip.GZIPOutputStream;
import org.apache.hc.client5.http.DnsResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Every domain leads to a small website on this computer. */
class WebsiteVisitorTests {

    private static final String PAGE = "<title>Trains</title><meta name=description content='To Goa'>";
    private static final PageDetails DETAILS = new PageDetails("Trains", "To Goa");
    private static final Duration LONGEST_VISIT = Duration.ofSeconds(2);

    private final List<HttpExchange> visits = new CopyOnWriteArrayList<>();

    HttpServer server;
    WebsiteVisitor visitor;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();

        visitor = visitorWith(new ThisComputer());
    }

    @AfterEach
    void stop() throws IOException {
        visitor.close();
        server.stop(0);
    }

    // Pages

    @Test
    void readsAPage() {
        answer("/trains", 200, "text/html; charset=utf-8", PAGE);

        assertThat(visitor.visit("http://a.example/trains?day=1#top")).contains(DETAILS);

        HttpExchange visit = visits.getFirst();
        assertThat(visit.getRequestURI()).hasToString("/trains?day=1");
        assertThat(visit.getRequestHeaders().getFirst("Host")).isEqualTo("a.example");
        assertThat(visit.getRequestHeaders().getFirst("User-Agent")).contains("VeryPlace", "https://veryplace.example");
        assertThat(visit.getRequestHeaders()).doesNotContainKeys("Cookie", "Referer", "Authorization");
    }

    @Test
    void readsAPageThatIsPacked() {
        handle("/", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.getResponseHeaders().add("Content-Encoding", "gzip");
            exchange.sendResponseHeaders(200, 0);

            try (var body = new GZIPOutputStream(exchange.getResponseBody())) {
                body.write(PAGE.getBytes(StandardCharsets.UTF_8));
            }
        });

        assertThat(visitor.visit("http://a.example/")).contains(DETAILS);
    }

    @ParameterizedTest
    @CsvSource({"200, application/pdf", "200, image/png", "200, ", "403, text/html", "404, text/html", "503, text/html"
    })
    void takesNothingFromOtherAnswers(int status, String type) {
        answer("/", status, type, PAGE);

        assertThat(visitor.visit("http://a.example/")).isEmpty();
    }

    @Test
    void staysCalmWithoutAnAnswer() {
        server.stop(0);

        assertThat(visitor.visit("http://a.example/")).isEmpty();
        assertThat(visitor.visit("http://a.example/%zz[")).isEmpty();
    }

    // Redirects

    @ParameterizedTest
    @ValueSource(strings = {"/new", "new", "//b.example/new", "http://b.example/new"})
    void followsARedirect(String location) {
        redirect("/old", location);
        answer("/new", 200, "text/html", PAGE);

        assertThat(visitor.visit("http://a.example/old")).contains(DETAILS);
        assertThat(visits).hasSize(2);
    }

    @Test
    void givesUpWhenThereAreTooMany() {
        redirect("/", "/");

        assertThat(visitor.visit("http://a.example/")).isEmpty();
        assertThat(visits).hasSize(6);
    }

    /** The title of a login page would be wrong for a private document. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://accounts.example.com/v3/start",
                "http://a.example/login?next=trains",
                "/users/sign_in",
                "/ServiceLogin"
            })
    void doesNotTakeTheTitleOfALogin(String location) {
        redirect("/trip", location);
        answer("/login", 200, "text/html", PAGE);

        assertThat(visitor.visit("http://a.example/trip")).isEmpty();
        assertThat(visits).hasSize(1);
    }

    @Test
    void takesTheTitleOfALoginThatTheUserSaved() {
        answer("/login", 200, "text/html", PAGE);

        assertThat(visitor.visit("http://a.example/login")).contains(DETAILS);
    }

    // Attacks

    /** The visitor from above reaches this computer, so only the check of the address makes the difference. */
    @Test
    void neverReachesAPrivateComputer() throws IOException {
        answer("/", 200, "text/html", PAGE);

        WebsiteVisitor careful = visitorWith(new PublicAddresses(WebsiteVisitorTests::thisComputer));

        assertThat(careful.visit("http://a.example/")).isEmpty();
        assertThat(visits).isEmpty();

        careful.close();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://127.0.0.1/",
                "http://169.254.169.254/latest/meta-data/",
                "http://[::1]/",
                "http://2130706433/",
                "http://localhost/",
                "http://database/",
                "http://db.internal/",
                "http://a.example:8080/",
                "https://a.example:80/",
                "file:///etc/passwd",
                "ftp://a.example/"
            })
    void doesNotFollowARedirectToAStrangePlace(String location) {
        redirect("/start", location);
        answer("/", 200, "text/html", PAGE);

        assertThat(visitor.visit("http://a.example/start")).isEmpty();
        assertThat(visits).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"http://a.example:8080/", "http://a.example:443/", "http://127.0.0.1/", "http://localhost/"})
    void doesNotOpenAStrangeAddress(String url) {
        answer("/", 200, "text/html", PAGE);

        assertThat(visitor.visit(url)).isEmpty();
        assertThat(visits).isEmpty();
    }

    @Test
    void readsOnlyTheStartOfAnEndlessPage() {
        byte[] filler = " ".repeat(64 * 1024).getBytes(StandardCharsets.UTF_8);

        handle("/", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, 0);

            OutputStream body = exchange.getResponseBody();
            body.write(PAGE.getBytes(StandardCharsets.UTF_8));

            while (true) {
                body.write(filler);
            }
        });

        Instant start = Instant.now();

        assertThat(visitor.visit("http://a.example/")).contains(DETAILS);
        assertThat(Duration.between(start, Instant.now())).isLessThan(LONGEST_VISIT);
    }

    /** Something comes all the time, so waiting for the next letter never takes too long. */
    @Test
    void stopsWhenAWebsiteIsVerySlow() {
        handle("/", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, 0);

            while (true) {
                exchange.getResponseBody().write(' ');
                exchange.getResponseBody().flush();
                sleep(Duration.ofMillis(100));
            }
        });

        Instant start = Instant.now();

        assertThat(visitor.visit("http://a.example/")).isEmpty();
        // The two clocks are never exactly the same.
        assertThat(Duration.between(start, Instant.now()))
                .isBetween(LONGEST_VISIT.minusMillis(100), LONGEST_VISIT.plusSeconds(2));
    }

    // Helpers

    private WebsiteVisitor visitorWith(DnsResolver addresses) {
        int port = server.getAddress().getPort();

        return new WebsiteVisitor(addresses, _ -> port, LONGEST_VISIT, "https://veryplace.example");
    }

    private static InetAddress[] thisComputer(String host) {
        return new InetAddress[] {InetAddress.getLoopbackAddress()};
    }

    private static class ThisComputer implements DnsResolver {

        @Override
        public InetAddress[] resolve(String host) {
            return thisComputer(host);
        }

        @Override
        public String resolveCanonicalHostname(String host) {
            return host;
        }
    }

    private void redirect(String path, String location) {
        handle(path, exchange -> {
            exchange.getResponseHeaders().add("Location", location);
            exchange.sendResponseHeaders(302, -1);
        });
    }

    private void answer(String path, int status, String type, String page) {
        byte[] content = page.getBytes(StandardCharsets.UTF_8);

        handle(path, exchange -> {
            if (type != null) {
                exchange.getResponseHeaders().add("Content-Type", type);
            }

            exchange.sendResponseHeaders(status, content.length);
            exchange.getResponseBody().write(content);
        });
    }

    private void handle(String path, Handler handler) {
        server.createContext(path, exchange -> {
            visits.add(exchange);

            try (exchange) {
                handler.handle(exchange);
            }
        });
    }

    private static void sleep(Duration time) {
        try {
            Thread.sleep(time);
        } catch (InterruptedException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private interface Handler {

        void handle(HttpExchange exchange) throws IOException;
    }
}
