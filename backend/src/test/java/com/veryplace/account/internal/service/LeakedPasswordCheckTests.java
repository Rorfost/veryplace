package com.veryplace.account.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;

/** Uses a small local server in place of the real service. */
class LeakedPasswordCheckTests {

    // The SHA-1 hash of "password" is 5BAA6 followed by this.
    private static final String REST_OF_HASH = "1E4C9B93F3F0682250B6CF8331B7EE68FD8";

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final CountDownLatch testFinished = new CountDownLatch(1);

    private HttpServer server;
    private CompromisedPasswordChecker checker;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();

        checker = PasswordConfiguration.leakedPasswordChecker(
                "http://localhost:" + server.getAddress().getPort() + "/range/");
    }

    @AfterEach
    void stopServer() {
        testFinished.countDown();
        server.stop(0);
    }

    @Test
    void findsALeakedPassword() {
        answer(200, REST_OF_HASH + ":12345");

        assertThat(checker.check("password").isCompromised()).isTrue();
    }

    @Test
    void acceptsAPasswordThatIsNotInTheList() {
        answer(200, "0000000000000000000000000000000000A:1");

        assertThat(checker.check("password").isCompromised()).isFalse();
    }

    @Test
    void sendsOnlyTheStartOfTheHash() {
        answer(200, "");

        checker.check("password");

        assertThat(requests).containsExactly("/range/5BAA6");
    }

    @Test
    void letsTheUserContinueWhenTheServiceFails() {
        answer(500, "");

        assertThat(checker.check("password").isCompromised()).isFalse();
    }

    @Test
    void letsTheUserContinueWhenTheServiceIsTooSlow() {
        server.createContext("/", exchange -> {
            try {
                testFinished.await(30, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });

        var start = System.nanoTime();
        var result = checker.check("password");
        var time = Duration.ofNanos(System.nanoTime() - start);

        assertThat(result.isCompromised()).isFalse();
        assertThat(time).isLessThan(Duration.ofSeconds(5));
    }

    private void answer(int status, String text) {
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestURI().toString());

            var body = text.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }
}
