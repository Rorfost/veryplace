package com.veryplace.account.internal.verification;

import com.veryplace.account.internal.shared.EmailLink;
import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Sends the link that confirms an email address. */
@Component
@RequiredArgsConstructor
class EmailVerificationEmails {

    // The part after "#" stays in the browser, so the code never reaches the logs of a server.
    private static final String CONFIRM_PAGE = "/confirm-email#token=";

    // Protects the inbox of a person whose email address a stranger types again and again.
    private static final RateLimit VERIFICATIONS = new RateLimit("verification-email", 10, Duration.ofDays(1));

    private final EmailVerificationService verifications;
    private final EmailSender emailSender;
    private final RateLimiter rateLimiter;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(EmailVerificationRequested event) {
        UUID accountId = event.accountId();

        // Count only emails that we send. Create the link last, because it stops the old link.
        if (verifications.needsNewLink(accountId) && rateLimiter.tryOnce(VERIFICATIONS, accountId.toString())) {
            verifications.createLink(accountId).map(this::confirmEmail).ifPresent(emailSender::send);
        }
    }

    private EmailMessage confirmEmail(EmailLink link) {
        return new EmailMessage(
                link.email(),
                "Confirm your email",
                List.of(
                        "Someone signed up for VeryPlace with this email address. If it was you, open the link and enter the password that you chose.",
                        "The link works once, and only for 24 hours.",
                        "If it was not you, you can ignore this email."),
                new EmailButton("Confirm email", frontend.addressOf(CONFIRM_PAGE + link.token())));
    }
}
