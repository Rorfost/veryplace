package com.veryplace.files.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Uses a real server, because only this one checks the size, reads the form and notices a broken connection. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, FileStorageTestConfiguration.class})
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class LargeFileTests {

    private static final int LARGEST = 20 * 1024 * 1024;
    private static final String CSRF_TOKEN = UUID.randomUUID().toString();

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    FakeFileStorage storage;

    UUID userId;
    String sessionCookie = "";

    /** Not with TestUsers: its login replaces the check of the CSRF cookie, also for the real server. */
    @BeforeEach
    void createUserAndLogIn() throws Exception {
        var email = UUID.randomUUID() + "@example.com";

        userId = jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Test user', ?, now()) RETURNING id
                        """)
                .params(email, passwordEncoder.encode("correct horse battery"))
                .query(UUID.class)
                .single();

        var login = send(
                "/api/v1/auth/login",
                MediaType.APPLICATION_JSON_VALUE,
                "{\"email\": \"%s\", \"password\": \"correct horse battery\"}"
                        .formatted(email)
                        .getBytes(StandardCharsets.UTF_8));

        sessionCookie = login.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith("__Host-session="))
                .map(cookie -> cookie.split(";")[0] + "; ")
                .findFirst()
                .orElseThrow();
    }

    @AfterEach
    void repairTheStorage() {
        storage.reset();
    }

    @Test
    void takesAFileWithExactly20Mb() throws Exception {
        byte[] content = randomBytes(LARGEST);

        var answer = send("/api/v1/files", form("मेरी फ़ाइल.bin", content));

        assertThat(answer.statusCode()).isEqualTo(201);
        assertThat(JsonPath.<String>read(answer.body(), "$.name")).isEqualTo("मेरी फ़ाइल.bin");
        assertThat(JsonPath.<Integer>read(answer.body(), "$.sizeBytes")).isEqualTo(LARGEST);
        assertThat(storage.contentOf(keyOfTheOnlyFile())).isEqualTo(content);
    }

    /** One byte too much, a little too much for the whole form, and a lot. */
    @ParameterizedTest
    @ValueSource(ints = {LARGEST + 1, LARGEST + 2 * 1024 * 1024, 2 * LARGEST})
    void refusesALargerFile(int size) throws Exception {
        var answer = send("/api/v1/files", form("large.bin", new byte[size]));

        assertThat(answer.statusCode()).isEqualTo(413);
        assertThat(JsonPath.<String>read(answer.body(), "$.code")).isEqualTo("FILE_TOO_LARGE");
        assertThat(JsonPath.<String>read(answer.body(), "$.detail")).contains("20 MB");
        assertThat(rows()).isZero();
    }

    /** For example when something between the browser and us cuts the request. */
    @Test
    void refusesAFormWithoutItsEnd() throws Exception {
        byte[] form = form("cut.bin", randomBytes(100_000));

        var answer = send("/api/v1/files", Arrays.copyOf(form, 50_000));

        assertThat(answer.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(answer.body(), "$.code")).isEqualTo("BAD_REQUEST");
        assertThat(rows()).isZero();
    }

    @Test
    void savesNothingWhenTheConnectionBreaks() throws Exception {
        byte[] form = form("cut.bin", randomBytes(100_000));
        String head = """
                POST /api/v1/files HTTP/1.1\r
                Host: localhost\r
                Cookie: %s\r
                X-XSRF-TOKEN: %s\r
                Content-Type: multipart/form-data; boundary=end\r
                Content-Length: %d\r
                \r
                """.formatted(cookies(), CSRF_TOKEN, form.length);

        try (var socket = new Socket("127.0.0.1", port)) {
            socket.getOutputStream().write(head.getBytes(StandardCharsets.US_ASCII));
            socket.getOutputStream().write(form, 0, 50_000);
            socket.shutdownOutput();

            // The end of the answer says that the server is done with this request.
            assertThat(new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8))
                    .doesNotContain("HTTP/1.1 2");
        }

        assertThat(rows()).isZero();
    }

    @Test
    void givesALargeFileBack() throws Exception {
        byte[] content = randomBytes(LARGEST);
        String id = upload(content);

        var answer = client.send(download(id), BodyHandlers.ofByteArray());

        assertThat(answer.statusCode()).isEqualTo(200);
        assertThat(answer.headers().firstValueAsLong("Content-Length")).hasValue(LARGEST);
        assertThat(answer.body()).isEqualTo(content);
        assertThat(storage.openStreams()).isZero();
    }

    /** Half of a file must never look like the whole file. The visitor sees the error at once and can try again. */
    @Test
    void aDownloadThatBreaksEndsWithAnError() throws Exception {
        String id = upload(randomBytes(1_000_000));
        storage.breakEveryDownloadInTheMiddle();

        assertThat(client.sendAsync(download(id), BodyHandlers.ofByteArray()))
                .failsWithin(Duration.ofSeconds(5))
                .withThrowableOfType(ExecutionException.class)
                .withCauseInstanceOf(IOException.class);
        assertThat(storage.openStreams()).isZero();
    }

    /** People often close the page during a download. It is not an error, and we must close the file. */
    @Test
    void aVisitorMayStopTheDownload(CapturedOutput output) throws Exception {
        String id = upload(randomBytes(LARGEST));

        try (var body = client.send(download(id), BodyHandlers.ofInputStream()).body()) {
            assertThat(body.readNBytes(1000)).hasSize(1000);
            assertThat(storage.openStreams()).isEqualTo(1);
        }

        await().atMost(Duration.ofSeconds(10)).until(() -> storage.openStreams() == 0);
        // The server writes to the log after it closed the file.
        Thread.sleep(300);
        assertThat(output).doesNotContain("API request failed", "Servlet.service()");
    }

    /** Otherwise a stranger could make the server read 20 MB again and again. */
    @ParameterizedTest
    @ValueSource(strings = {"", "_csrf"})
    void refusesAnUploadWithoutTheHeaderBeforeItReadsTheFile(String tokenInTheForm) throws Exception {
        String token = tokenInTheForm.isEmpty()
                ? ""
                : "--end\r\nContent-Disposition: form-data; name=\"_csrf\"\r\n\r\n" + CSRF_TOKEN + "\r\n";
        String startOfTheRequest = """
                POST /api/v1/files HTTP/1.1\r
                Host: localhost\r
                Cookie: %s\r
                Content-Type: multipart/form-data; boundary=end\r
                Content-Length: %d\r
                \r
                %s--end\r
                """.formatted(cookies(), LARGEST, token);

        try (var socket = new Socket("127.0.0.1", port)) {
            socket.setSoTimeout(5_000);
            socket.getOutputStream().write(startOfTheRequest.getBytes(StandardCharsets.US_ASCII));

            // The rest of the file never comes, so an answer proves that the server does not wait for it.
            var answer = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            assertThat(answer.readLine()).startsWith("HTTP/1.1 403");
        }
    }

    /** Only one address takes files. All others must not read 20 MB before they refuse. */
    @Test
    void refusesAFileAtAnotherAddress() throws Exception {
        var answer = send("/api/v1/texts", form("a.bin", new byte[10]));

        assertThat(answer.statusCode()).isEqualTo(415);
    }

    private String upload(byte[] content) throws Exception {
        return JsonPath.read(send("/api/v1/files", form("a.bin", content)).body(), "$.id");
    }

    private HttpRequest download(String id) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/files/" + id + "/content"))
                .header("Cookie", cookies())
                .build();
    }

    private HttpResponse<String> send(String path, byte[] form) throws Exception {
        return send(path, "multipart/form-data; boundary=end", form);
    }

    private HttpResponse<String> send(String path, String contentType, byte[] body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", contentType)
                .header("Cookie", cookies())
                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                .POST(BodyPublishers.ofByteArray(body))
                .build();

        return client.send(request, BodyHandlers.ofString());
    }

    private String cookies() {
        return sessionCookie + "XSRF-TOKEN=" + CSRF_TOKEN;
    }

    /** The form as a browser sends it. */
    private static byte[] form(String name, byte[] content) throws IOException {
        var form = new ByteArrayOutputStream();

        form.write("""
                --end\r
                Content-Disposition: form-data; name="file"; filename="%s"\r
                Content-Type: application/octet-stream\r
                \r
                """.formatted(name).getBytes(StandardCharsets.UTF_8));
        form.write(content);
        form.write("\r\n--end--\r\n".getBytes(StandardCharsets.UTF_8));

        return form.toByteArray();
    }

    private static byte[] randomBytes(int size) {
        byte[] bytes = new byte[size];
        new Random(11).nextBytes(bytes);

        return bytes;
    }

    private FileKey keyOfTheOnlyFile() {
        return new FileKey(jdbc.sql("SELECT storage_key FROM files WHERE account_id = ?")
                .param(userId)
                .query(String.class)
                .single());
    }

    private int rows() {
        return jdbc.sql("SELECT count(*) FROM files WHERE account_id = ?")
                .param(userId)
                .query(Integer.class)
                .single();
    }
}
