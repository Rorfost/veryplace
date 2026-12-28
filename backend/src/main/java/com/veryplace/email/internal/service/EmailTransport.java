package com.veryplace.email.internal.service;

import com.veryplace.email.EmailException;
import jakarta.mail.internet.MimeMessage;

/** Hands a finished email to one email service. To use another service, add another class like this. */
public interface EmailTransport {

    /**
     * @throws TemporaryEmailException when it can help to try again
     * @throws EmailException when trying again does not help
     */
    void send(MimeMessage email);
}
