package com.veryplace.email.internal.provider;

import com.veryplace.email.internal.service.EmailTransport;
import com.veryplace.email.internal.service.TemporaryEmailException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;

/** Sends to the test inbox (Mailpit) on a developer's computer. Many hosts block SMTP, so do not use it there. */
@RequiredArgsConstructor
class SmtpTransport implements EmailTransport {

    private final JavaMailSender mailSender;

    @Override
    public void send(MimeMessage email) {
        try {
            mailSender.send(email);
        } catch (MailException exception) {
            // The original error can hold the address, so do not pass it on.
            throw new TemporaryEmailException("The test inbox did not take the email. Is Mailpit running?");
        }
    }
}
