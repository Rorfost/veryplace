package com.veryplace.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Sends real emails to a real test inbox (Mailpit) and reads them there. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class EmailSenderTests {

    private static final EmailButton BUTTON =
            new EmailButton("Confirm email", "http://localhost:3000/confirm#code=abc&x=1");

    // Testcontainers stops it after the tests.
    @SuppressWarnings("resource")
    @Container
    static final GenericContainer<?> MAILPIT = new GenericContainer<>("axllent/mailpit:v1.35.1")
            .withExposedPorts(1025, 8025)
            .waitingFor(Wait.forHttp("/readyz").forPort(8025));

    // A new address for each test, so each test finds only its own email.
    private final String to = UUID.randomUUID() + "@example.com";

    @Autowired
    EmailSender emailSender;

    @DynamicPropertySource
    static void useMailpit(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", MAILPIT::getHost);
        registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
    }

    @Test
    void sendsAnEmail() {
        emailSender.send(new EmailMessage(to, "Confirm your email", List.of("First text.", "Second text."), BUTTON));

        var email = receivedEmail();

        assertThat(JsonPath.<String>read(email, "$.Subject")).isEqualTo("Confirm your email");
        assertThat(JsonPath.<String>read(email, "$.From.Name")).isEqualTo("VeryPlace");
        assertThat(JsonPath.<String>read(email, "$.To[0].Address")).isEqualTo(to);

        assertThat(JsonPath.<String>read(email, "$.HTML"))
                .contains("Confirm your email", "First text.", "Second text.", "Confirm email")
                .contains("href=\"http://localhost:3000/confirm#code=abc&amp;x=1\"");
    }

    @Test
    void addsAPlainTextVersion() {
        emailSender.send(new EmailMessage(to, "Confirm your email", List.of("First text.", "Second text."), BUTTON));

        assertThat(JsonPath.<String>read(receivedEmail(), "$.Text").replace("\r\n", "\n"))
                .startsWith("""
                        Confirm your email

                        First text.

                        Second text.

                        Confirm email:
                        http://localhost:3000/confirm#code=abc&x=1
                        """)
                .doesNotContain("<");
    }

    @Test
    void sendsAnEmailWithoutAButton() {
        emailSender.send(new EmailMessage(to, "Welcome", List.of("Hello."), null));

        assertThat(JsonPath.<String>read(receivedEmail(), "$.HTML"))
                .contains("Hello.")
                .doesNotContain("href=");
    }

    // Honest emails say this, and spam filters look for it.
    @Test
    void saysWhoSendsTheEmailAndWhyThisPersonGetsIt() {
        emailSender.send(new EmailMessage(to, "Welcome", List.of("Hello."), null));

        var email = receivedEmail();

        for (String version : List.of("$.HTML", "$.Text")) {
            assertThat(JsonPath.<String>read(email, version).replaceAll("\\s+", " "))
                    .contains("because someone used the address " + to + " on VeryPlace")
                    .contains("http://localhost:3000")
                    .contains("Questions? Write to help@example.com");
        }
    }

    @Test
    void showsHtmlAndOtherLettersAsPlainText() {
        emailSender.send(new EmailMessage(to, "नमस्ते <b>", List.of("Hello <script>alert(1)</script> राज"), null));

        var email = receivedEmail();

        assertThat(JsonPath.<String>read(email, "$.Subject")).isEqualTo("नमस्ते <b>");
        assertThat(JsonPath.<String>read(email, "$.HTML"))
                .contains("&lt;script&gt;", "राज", "नमस्ते &lt;b&gt;")
                .doesNotContain("<script>");
    }

    // "multipart/mixed" is for emails with files. Some email apps then show a paperclip.
    @Test
    void doesNotLookLikeAnEmailWithAFile() {
        emailSender.send(new EmailMessage(to, "Welcome", List.of("Hello."), null));

        String id = JsonPath.read(receivedEmail(), "$.ID");
        var headers = askInbox("message/{id}/headers", id);

        assertThat(JsonPath.<String>read(headers, "$['Content-Type'][0]")).doesNotContain("multipart/mixed");
    }

    @Test
    void doesNotShowTheNameOfOurServer() {
        emailSender.send(new EmailMessage(to, "Welcome", List.of("Hello."), null));

        assertThat(JsonPath.<String>read(receivedEmail(), "$.MessageID")).endsWith("@example.com");
    }

    @Test
    void keepsPrivateDataOutOfTheLogs(CapturedOutput output) {
        var message = new EmailMessage(to, "Private subject", List.of("Private text"), BUTTON);

        emailSender.send(message);

        assertThat(output).doesNotContain(to, "Private", "code=abc");
        assertThat(message.toString()).doesNotContain(to, "Private", "code=abc");
        assertThat(BUTTON.toString()).doesNotContain("code=abc");
    }

    @Test
    void refusesExtraLinesAndStrangeLinks() {
        assertThatThrownBy(() -> new EmailMessage(to, "Hi\r\nBcc: other@example.com", List.of(), null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new EmailMessage(to + "\nBcc: other@example.com", "Hi", List.of(), null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new EmailButton("Open", "javascript:alert(1)"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private String receivedEmail() {
        var emails = askInbox("search?query={query}", "to:" + to);
        List<String> ids = JsonPath.read(emails, "$.messages[*].ID");

        assertThat(ids).hasSize(1);

        return askInbox("message/{id}", ids.getFirst());
    }

    private static String askInbox(String path, String value) {
        var address = "http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025) + "/api/v1/";

        return RestClient.create(address).get().uri(path, value).retrieve().body(String.class);
    }
}
