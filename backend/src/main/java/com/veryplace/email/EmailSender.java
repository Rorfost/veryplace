package com.veryplace.email;

/** What other modules use to send an email. */
public interface EmailSender {

    /**
     * Sends the email now, and tries again after a short problem. This can take several seconds, so call it in the
     * background, never while a user waits.
     *
     * @throws EmailException when the email could not be sent
     */
    void send(EmailMessage message);
}
