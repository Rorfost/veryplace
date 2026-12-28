package com.veryplace.sharing.internal.links;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

/** A small copy of Google Web Risk on this computer. */
class FakeWebRisk {

    static final String KEY = "secret-web-risk-key";

    private final List<URI> questions = new CopyOnWriteArrayList<>();
    private final HttpServer server;

    private volatile String answer;
    private volatile int status;
    private volatile Duration delay;

    FakeWebRisk() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }

        server.createContext("/", this::answer);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();

        reset();
    }

    String address() {
        return "http://localhost:" + server.getAddress().getPort() + "/v1/uris:search";
    }

    void stop() {
        server.stop(0);
    }

    void reset() {
        questions.clear();
        delay = Duration.ZERO;
        saySafe();
    }

    void saySafe() {
        status = 200;
        answer = "{}";
    }

    void sayDangerous(Instant until) {
        status = 200;
        answer = """
                {"threat": {"threatTypes": ["SOCIAL_ENGINEERING"], "expireTime": "%s"}}
                """.formatted(until);
    }

    void fail(int newStatus) {
        status = newStatus;
        answer = "{}";
    }

    void waitBeforeEveryAnswer(Duration newDelay) {
        delay = newDelay;
    }

    /** What our app asked, with everything after "?". */
    List<String> questions() {
        return questions.stream().map(URI::getQuery).toList();
    }

    private void answer(HttpExchange exchange) throws IOException {
        questions.add(exchange.getRequestURI());

        try {
            Thread.sleep(delay);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        boolean knowsUs = KEY.equals(exchange.getRequestHeaders().getFirst("X-Goog-Api-Key"));
        byte[] body = (knowsUs ? answer : "{}").getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(knowsUs ? status : 403, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }
}
