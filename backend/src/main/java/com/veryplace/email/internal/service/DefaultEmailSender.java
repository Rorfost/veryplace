package com.veryplace.email.internal.service;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.SupportProperties;
import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

/** Turns a message into a finished email with our design, and sends it with the chosen email service. */
@Service
class DefaultEmailSender implements EmailSender {

    private static final String SENDER_NAME = "VeryPlace";
    private static final int MAX_RETRIES = 2;

    private final ITemplateEngine templates;
    private final EmailTransport transport;
    private final RetryTemplate retries;
    private final String from;
    private final String website;
    private final SupportProperties support;

    DefaultEmailSender(
            ITemplateEngine templates,
            EmailTransport transport,
            EmailProperties properties,
            FrontendProperties frontend,
            SupportProperties support) {
        this.templates = templates;
        this.transport = transport;
        this.from = properties.from();
        this.website = frontend.address();
        this.support = support;

        // Waits longer before the second retry, to give the service more time.
        RetryPolicy policy = RetryPolicy.builder()
                .includes(TemporaryEmailException.class)
                .maxRetries(MAX_RETRIES)
                .delay(properties.retryDelay())
                .multiplier(3)
                .build();

        this.retries = new RetryTemplate(policy);
    }

    @Override
    public void send(EmailMessage message) {
        MimeMessage email = createEmail(message);

        retries.invoke(() -> transport.send(email));
    }

    private MimeMessage createEmail(EmailMessage message) {
        MimeMessage email = new MimeMessage((Session) null);

        try {
            MimeMessageHelper helper = new MimeMessageHelper(
                    email, MimeMessageHelper.MULTIPART_MODE_RELATED, StandardCharsets.UTF_8.name());
            helper.setFrom(from, SENDER_NAME);
            helper.setTo(message.to());
            helper.setSubject(message.subject());
            helper.setText(plainText(message), html(message));

            // Stops automatic "I am on holiday" answers.
            email.setHeader("Auto-Submitted", "auto-generated");

            email.saveChanges();
            // Java's own ID shows the name of our server. Every try uses this same ID.
            email.setHeader("Message-ID", "<" + UUID.randomUUID() + from.substring(from.indexOf('@')) + ">");
        } catch (MessagingException | UnsupportedEncodingException exception) {
            // The original error can hold the address, so do not pass it on.
            throw new EmailException(
                    "The email could not be created: " + exception.getClass().getSimpleName());
        }

        return email;
    }

    private String html(EmailMessage message) {
        Context values = new Context();
        values.setVariable("message", message);
        values.setVariable("reason", reason(message));
        values.setVariable("contact", contact());

        return templates.process("email/message", values);
    }

    // For email apps that do not show HTML. Emails without it also land in spam more often.
    private String plainText(EmailMessage message) {
        StringBuilder text = new StringBuilder(message.subject()).append("\n\n");

        message.paragraphs().forEach(paragraph -> text.append(paragraph).append("\n\n"));

        if (message.button() != null) {
            text.append(message.button().label())
                    .append(":\n")
                    .append(message.button().address())
                    .append("\n\n");
        }

        if (message.stop() != null) {
            text.append(message.stop().label())
                    .append(": ")
                    .append(message.stop().address())
                    .append("\n\n");
        }

        return text.append("--\n")
                .append(reason(message))
                .append('\n')
                .append(contact())
                .append('\n')
                .toString();
    }

    /** Someone else can type the address by mistake, so this does not say that the person has an account. */
    private static String reason(EmailMessage message) {
        return "You get this email because someone used the address " + message.to() + " on VeryPlace.";
    }

    private String contact() {
        String sender = "VeryPlace, " + website;

        return support.hasEmail() ? sender + ". Questions? Write to " + support.email() + "." : sender;
    }
}
