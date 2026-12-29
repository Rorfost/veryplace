package com.veryplace.account.internal.passwordreset;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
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

/** Sends the link to choose a new password, and tells the owner when the password was changed. */
@Component
@RequiredArgsConstructor
class PasswordResetEmails {

    // The part after "#" stays in the browser, so the code never reaches the logs of a server.
    private static final String RESET_PAGE = "/reset-password#token=";

    private static final String LOGIN_PAGE = "/login";

    // Protects the inbox of a person whose email address a stranger types again and again.
    private static final RateLimit PASSWORD_RESETS = new RateLimit("password-reset-email", 10, Duration.ofDays(1));

    private final AccountService accounts;
    private final PasswordResetService passwordResets;
    private final EmailSender emailSender;
    private final RateLimiter rateLimiter;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(PasswordResetRequested event) {
        UUID accountId = event.accountId();

        // Count only emails that we send. Create the link last, because it stops the old link.
        if (passwordResets.needsNewLink(accountId) && rateLimiter.tryOnce(PASSWORD_RESETS, accountId.toString())) {
            passwordResets.createLink(accountId).map(this::resetPassword).ifPresent(emailSender::send);
        }
    }

    @Async
    @TransactionalEventListener
    void on(PasswordChanged event) {
        accounts.findById(event.accountId()).map(this::passwordChanged).ifPresent(emailSender::send);
    }

    private EmailMessage resetPassword(EmailLink link) {
        return new EmailMessage(
                link.email(),
                "Choose a new VeryPlace password",
                List.of(
                        "Someone asked for a new password for your VeryPlace account. If it was you, open the link and choose one.",
                        "The link works once, and only for 1 hour.",
                        "If it was not you, you can ignore this email. Your password stays the same."),
                new EmailButton("Choose a new password", frontend.addressOf(RESET_PAGE + link.token())));
    }

    private EmailMessage passwordChanged(Account account) {
        return new EmailMessage(
                account.email(),
                "Your password was changed",
                List.of(
                        "The password of your VeryPlace account was changed, and you were logged out on all devices. If it was you, log in with the new password.",
                        "If it was not you, someone else may be able to read your emails. First change the password of your email account. Then choose a new VeryPlace password on the login page."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }
}
