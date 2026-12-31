package com.veryplace.email.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.SupportProperties;
import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;

class DefaultEmailSenderTests {

    private static final EmailMessage MESSAGE = new EmailMessage("raj@example.com", "Welcome", List.of("Hello."), null);

    private static final EmailProperties PROPERTIES = new EmailProperties(
            EmailProperties.Provider.SMTP,
            "veryplace@example.com",
            Duration.ofMillis(1),
            new EmailProperties.Gmail("", "", ""));

    /** The ID of the email at each try. */
    private final List<String> tries = new ArrayList<>();

    @Test
    void triesAgainWithTheSameEmailAfterAShortProblem() {
        var sender = senderThatFails(2, new TemporaryEmailException("Too slow"));

        assertThatCode(() -> sender.send(MESSAGE)).doesNotThrowAnyException();

        assertThat(tries).hasSize(3);
        assertThat(tries.getFirst()).isNotBlank();
        assertThat(tries).containsOnly(tries.getFirst());
    }

    @Test
    void stopsAfterThreeTries() {
        var problem = new TemporaryEmailException("Too slow");
        var sender = senderThatFails(10, problem);

        assertThatThrownBy(() -> sender.send(MESSAGE)).isSameAs(problem);

        assertThat(tries).hasSize(3);
    }

    @Test
    void doesNotTryAgainAfterAClearMistake() {
        var problem = new EmailException("Wrong address");
        var sender = senderThatFails(10, problem);

        assertThatThrownBy(() -> sender.send(MESSAGE)).isSameAs(problem);

        assertThat(tries).hasSize(1);
    }

    private DefaultEmailSender senderThatFails(int times, EmailException problem) {
        // An engine without setup treats the template name as the text, which is enough here.
        return new DefaultEmailSender(
                new SpringTemplateEngine(),
                email -> {
                    tries.add(messageId(email));

                    if (tries.size() <= times) {
                        throw problem;
                    }
                },
                PROPERTIES,
                new FrontendProperties("https://example.com"),
                new SupportProperties(""));
    }

    private static String messageId(MimeMessage email) {
        try {
            return email.getMessageID();
        } catch (MessagingException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
