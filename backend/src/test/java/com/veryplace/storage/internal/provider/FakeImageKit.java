package com.veryplace.storage.internal.provider;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** A small copy of ImageKit on this computer. It answers like the real one did in our test of December 2026. */
class FakeImageKit {

    static final String PRIVATE_KEY = "private_secret-key";
    static final String FOLDER = "veryplace-test";

    private static final Pattern PART =
            Pattern.compile("name=\"(\\w+)\"(; filename=\"([^\"]*)\")?.*?\r\n\r\n(.*?)\r\n--", Pattern.DOTALL);

    /** The files by their path, such as "/veryplace-test/0123...". */
    private final Map<String, SavedFile> files = new ConcurrentHashMap<>();

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final HttpServer server;

    private volatile int failures;
    private volatile int failureStatus;
    private volatile Duration delay = Duration.ZERO;
    private volatile String mime = "application/pdf";
    private volatile boolean makesFilesPublic;
    private volatile boolean losesTheEnd;

    FakeImageKit() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }

        server.createContext("/", this::answer);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    ImageKitProperties settings() {
        String address = "http://localhost:" + server.getAddress().getPort();

        return new ImageKitProperties(
                PRIVATE_KEY,
                address + "/cdn/",
                FOLDER,
                address + "/upload",
                address + "/v1",
                Duration.ofMillis(1),
                Duration.ofSeconds(1));
    }

    void stop() {
        server.stop(0);
    }

    /** The next requests get this status, and then everything works again. */
    void failNext(int times, int status) {
        failures = times;
        failureStatus = status;
    }

    void waitBeforeEveryAnswer(Duration newDelay) {
        delay = newDelay;
    }

    void recognizeEveryFileAs(String newMime) {
        mime = newMime;
    }

    void makeFilesPublic() {
        makesFilesPublic = true;
    }

    void loseTheEndOfEveryFile() {
        losesTheEnd = true;
    }

    /** Such as "POST /upload" or "GET /v1/files". */
    List<String> requests() {
        return requests;
    }

    SavedFile file(String key) {
        return files.get("/" + FOLDER + "/" + key);
    }

    private void answer(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        requests.add(exchange.getRequestMethod() + " " + path);

        byte[] body = exchange.getRequestBody().readAllBytes();
        sleep();

        if (failures > 0) {
            failures--;
            send(exchange, failureStatus, "{\"message\": \"Expected by the test\"}");
        } else if (path.startsWith("/cdn/")) {
            deliver(exchange, path.substring("/cdn".length()));
        } else if (!isOwner(exchange)) {
            send(exchange, 403, "{}");
        } else if (path.equals("/upload")) {
            upload(exchange, new String(body, StandardCharsets.ISO_8859_1));
        } else {
            manage(exchange, path);
        }
    }

    private void upload(HttpExchange exchange, String body) throws IOException {
        Map<String, String> fields = new ConcurrentHashMap<>();
        Matcher part = PART.matcher(body);
        int start = 0;

        while (part.find(start)) {
            fields.put(part.group(1), part.group(4));
            // The end of one part is also the start of the next one.
            start = part.end() - 2;

            // Without a file name, the real service reads the content as the address of a file.
            if (part.group(1).equals("file") && part.group(3) == null) {
                send(exchange, 400, "{}");
                return;
            }
        }

        byte[] content = fields.get("file").getBytes(StandardCharsets.ISO_8859_1);
        String path = "/" + fields.get("folder") + "/" + fields.get("fileName");
        boolean isPrivate = "true".equals(fields.get("isPrivateFile")) && !makesFilesPublic;

        // The real service adds random letters to the name unless we say no.
        if (!"false".equals(fields.get("useUniqueFileName"))) {
            path += "_x7Kq";
        }

        SavedFile old = files.get(path);
        String id = old == null ? UUID.randomUUID().toString() : old.id();
        files.put(path, new SavedFile(id, content, isPrivate));

        int size = losesTheEnd ? content.length - 1 : content.length;
        send(exchange, 200, "{\"fileId\": \"%s\", \"filePath\": \"%s\", \"size\": %d}".formatted(id, path, size));
    }

    private void manage(HttpExchange exchange, String path) throws IOException {
        if (path.equals("/v1/files")) {
            search(exchange);
            return;
        }

        String id = path.split("/")[3];
        Map.Entry<String, SavedFile> file = files.entrySet().stream()
                .filter(entry -> entry.getValue().id().equals(id))
                .findFirst()
                .orElse(null);

        if (file == null) {
            send(exchange, 404, "{}");
        } else if (exchange.getRequestMethod().equals("DELETE")) {
            files.remove(file.getKey());
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        } else {
            send(
                    exchange,
                    200,
                    "{\"mime\": \"%s\", \"isPrivateFile\": %s}"
                            .formatted(mime, file.getValue().isPrivate()));
        }
    }

    private void search(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String found = files.entrySet().stream()
                .filter(file -> query.equals("searchQuery=name = \"%s\"".formatted(nameIn(file.getKey()))))
                .map(file -> "{\"fileId\": \"%s\", \"name\": \"%s\"}"
                        .formatted(file.getValue().id(), nameIn(file.getKey())))
                .findFirst()
                .orElse("");

        send(exchange, 200, "[" + found + "]");
    }

    private void deliver(HttpExchange exchange, String path) throws IOException {
        SavedFile file = files.get(path);

        if (exchange.getRequestHeaders().containsKey("Authorization") || !isSigned(exchange, path)) {
            send(exchange, 403, "{}");
        } else if (file == null) {
            send(exchange, 404, "{}");
        } else {
            exchange.sendResponseHeaders(200, file.content().length);
            exchange.getResponseBody().write(file.content());
            exchange.close();
        }
    }

    /** Without "tr=orig-true", the real service changes pictures. */
    private static boolean isSigned(HttpExchange exchange, String path) {
        Matcher question = Pattern.compile("tr=orig-true&ik-t=(\\d+)&ik-s=([0-9a-f]{40})")
                .matcher(String.valueOf(exchange.getRequestURI().getRawQuery()));

        if (!question.matches()) {
            return false;
        }

        Instant end = Instant.ofEpochSecond(Long.parseLong(question.group(1)));
        String expected = hmac(path.substring(1) + "?tr=orig-true" + question.group(1));

        return end.isAfter(Instant.now()) && expected.equals(question.group(2));
    }

    private static String hmac(String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(PRIVATE_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));

            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static boolean isOwner(HttpExchange exchange) {
        String expected = Base64.getEncoder().encodeToString((PRIVATE_KEY + ":").getBytes(StandardCharsets.UTF_8));

        return ("Basic " + expected).equals(exchange.getRequestHeaders().getFirst("Authorization"));
    }

    private static String nameIn(String path) {
        return URLDecoder.decode(path.substring(path.lastIndexOf('/') + 1), StandardCharsets.UTF_8);
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private void sleep() {
        try {
            Thread.sleep(delay);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    record SavedFile(String id, byte[] content, boolean isPrivate) {}
}
