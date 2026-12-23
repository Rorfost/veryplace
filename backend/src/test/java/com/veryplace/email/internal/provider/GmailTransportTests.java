package com.veryplace.email.internal.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import com.veryplace.email.EmailException;
import com.veryplace.email.internal.service.EmailProperties;
import com.veryplace.email.internal.service.TemporaryEmailException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayInputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Uses a small local server in place of Google. */
class GmailTransportTests {

    private static final String TOKEN = "{\"access_token\": \"access-1\", \"expires_in\": 3599}";
    private static final String EXPIRED_TOKEN = "{\"access_token\": \"access-1\", \"expires_in\": 0}";
    private static final String SENT = "{\"id\": \"1\"}";

    private final List<Request> tokenRequests = new CopyOnWriteArrayList<>();
    private final List<Request> sendRequests = new CopyOnWriteArrayList<>();
    private final Deque<Answer> tokenAnswers = new ArrayDeque<>();
    private final Deque<Answer> sendAnswers = new ArrayDeque<>();

    private HttpServer google;
    private GmailTransport transport;

    @BeforeEach
    void startServer() throws Exception {
        google = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        answer("/token", tokenRequests, tokenAnswers);
        answer("/send", sendRequests, sendAnswers);
        google.start();

        var address = "http://localhost:" + google.getAddress().getPort();
        var settings = new EmailProperties.Gmail("my-id", "my-secret", "my-refresh-token");
        transport = new GmailTransport(settings, address + "/token", address + "/send");
    }

    @AfterEach
    void stopServer() {
        google.stop(0);
    }

    @Test
    void sendsTheEmailWithAnAccessToken() throws Exception {
        tokenAnswers.add(new Answer(200, TOKEN));
        sendAnswers.add(new Answer(200, SENT));

        transport.send(email());

        assertThat(tokenRequests)
                .singleElement()
                .extracting(Request::body, InstanceOfAssertFactories.STRING)
                .contains("grant_type=refresh_token", "client_id=my-id", "client_secret=my-secret")
                .contains("refresh_token=my-refresh-token");

        var request = sendRequests.getFirst();
        assertThat(request.authorization()).isEqualTo("Bearer access-1");

        var received = Base64.getUrlDecoder().decode(JsonPath.<String>read(request.body(), "$.raw"));
        var email = new MimeMessage((Session) null, new ByteArrayInputStream(received));
        assertThat(email.getSubject()).isEqualTo("नमस्ते");
        assertThat(email.getAllRecipients()).containsExactly(new InternetAddress("raj@example.com"));
    }

    @Test
    void usesTheAccessTokenAgainUntilItExpires() throws Exception {
        tokenAnswers.add(new Answer(200, TOKEN));
        sendAnswers.addAll(List.of(new Answer(200, SENT), new Answer(200, SENT)));

        transport.send(email());
        transport.send(email());

        assertThat(tokenRequests).hasSize(1);
        assertThat(sendRequests).hasSize(2);
    }

    @Test
    void getsANewAccessTokenWhenTheOldOneExpired() throws Exception {
        tokenAnswers.addAll(List.of(new Answer(200, EXPIRED_TOKEN), new Answer(200, TOKEN)));
        sendAnswers.addAll(List.of(new Answer(200, SENT), new Answer(200, SENT)));

        transport.send(email());
        transport.send(email());

        assertThat(tokenRequests).hasSize(2);
    }

    @Test
    void getsANewAccessTokenWhenGmailRefusesTheOldOne() throws Exception {
        tokenAnswers.addAll(List.of(new Answer(200, TOKEN), new Answer(200, TOKEN)));
        sendAnswers.addAll(List.of(new Answer(401, "{}"), new Answer(200, SENT)));

        assertThatThrownBy(() -> transport.send(email())).isInstanceOf(TemporaryEmailException.class);
        transport.send(email());

        assertThat(tokenRequests).hasSize(2);
    }

    @ParameterizedTest
    @CsvSource({"429, {}", "500, {}", "503, {}", "403, userRateLimitExceeded"})
    void asksToTryAgainAfterAShortProblem(int status, String body) {
        tokenAnswers.add(new Answer(200, TOKEN));
        sendAnswers.add(new Answer(status, body));

        assertThatThrownBy(() -> transport.send(email())).isInstanceOf(TemporaryEmailException.class);
    }

    @Test
    void asksToTryAgainWhenGoogleDoesNotAnswer() {
        google.stop(0);

        assertThatThrownBy(() -> transport.send(email())).isInstanceOf(TemporaryEmailException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 403, 404})
    void doesNotAskToTryAgainAfterAClearMistake(int status) {
        tokenAnswers.add(new Answer(200, TOKEN));
        sendAnswers.add(new Answer(status, "Invalid To header: raj@example.com"));

        var problem = catchThrowable(() -> transport.send(email()));

        assertThat(problem)
                .isInstanceOf(EmailException.class)
                .isNotInstanceOf(TemporaryEmailException.class)
                .hasMessageContaining(String.valueOf(status))
                .hasNoCause();
        assertThat(problem.getMessage()).doesNotContain("raj@example.com");
    }

    @Test
    void explainsWhenGoogleEndedOurAccess() {
        tokenAnswers.add(new Answer(400, "{\"error\": \"invalid_grant\"}"));

        assertThatThrownBy(() -> transport.send(email()))
                .isInstanceOf(EmailException.class)
                .isNotInstanceOf(TemporaryEmailException.class)
                .hasMessageContaining("refresh token");

        assertThat(sendRequests).isEmpty();
    }

    private static MimeMessage email() throws Exception {
        var email = new MimeMessage((Session) null);
        email.setRecipients(MimeMessage.RecipientType.TO, "raj@example.com");
        email.setSubject("नमस्ते", "UTF-8");
        email.setText("Hello");

        return email;
    }

    private void answer(String path, List<Request> requests, Deque<Answer> answers) {
        google.createContext(path, exchange -> {
            var body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add(new Request(exchange.getRequestHeaders().getFirst("Authorization"), body));

            var answer = answers.remove();
            var bytes = answer.body().getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(answer.status(), bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }

    record Request(String authorization, String body) {}

    record Answer(int status, String body) {}
}
