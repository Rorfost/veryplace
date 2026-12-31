package com.veryplace.email;

import java.util.List;

/**
 * One email to one person. The email module adds the design.
 *
 * @param subject also shown as the title of the email
 * @param paragraphs plain text. HTML is shown as text, so names from users are safe here
 * @param button null when there is nothing to do
 * @param stop a small link under everything that stops such emails. Null for an email that has none
 */
public record EmailMessage(String to, String subject, List<String> paragraphs, EmailButton button, EmailButton stop) {

    public EmailMessage {
        // A line break here could add hidden extra receivers to the email.
        if (hasLineBreak(to) || hasLineBreak(subject)) {
            throw new IllegalArgumentException("The address and the subject of an email must be on one line");
        }

        paragraphs = List.copyOf(paragraphs);
    }

    public EmailMessage(String to, String subject, List<String> paragraphs, EmailButton button) {
        this(to, subject, paragraphs, button, null);
    }

    public EmailMessage withStop(EmailButton newStop) {
        return new EmailMessage(to, subject, paragraphs, button, newStop);
    }

    private static boolean hasLineBreak(String text) {
        return text.contains("\r") || text.contains("\n");
    }

    /** Leaves everything out, because emails hold private data and secret links. */
    @Override
    public String toString() {
        return "EmailMessage[hidden]";
    }
}
