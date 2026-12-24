package com.veryplace.account.internal.service;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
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

/**
 * Sends the emails about accounts, in the background.
 *
 * <p>No database transaction is open while an email is sent, because sending can take several seconds. Never put the
 * user's name in these emails: a stranger may have typed it, together with someone else's address.
 */
@Component
@RequiredArgsConstructor
class AccountEmails {

    // The part after "#" stays in the browser, so the code never reaches the logs of a server.
    private static final String CONFIRM_PAGE = "/confirm-email#token=";
    private static final String RESET_PAGE = "/reset-password#token=";
    private static final String LOGIN_PAGE = "/login";

    // Protects the inbox of a person whose email address a stranger types again and again.
    private static final RateLimit VERIFICATIONS = new RateLimit("verification-email", 10, Duration.ofDays(1));
    private static final RateLimit PASSWORD_RESETS = new RateLimit("password-reset-email", 10, Duration.ofDays(1));
    private static final RateLimit REPEATED_SIGN_UPS = new RateLimit("repeated-sign-up-email", 3, Duration.ofDays(1));

    private final AccountService accounts;
    private final EmailVerificationService verifications;
    private final PasswordResetService passwordResets;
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

    @Async
    @TransactionalEventListener
    void on(SignUpRepeated event) {
        // Finds no deleted accounts, so they get no email.
        accounts.findById(event.accountId())
                .filter(account ->
                        rateLimiter.tryOnce(REPEATED_SIGN_UPS, account.id().toString()))
                .map(this::alreadyHasAccount)
                .ifPresent(emailSender::send);
    }

    @Async
    @TransactionalEventListener
    void on(PasswordResetRequested event) {
        UUID accountId = event.accountId();

        // In the same order as above, for the same reasons.
        if (passwordResets.needsNewLink(accountId) && rateLimiter.tryOnce(PASSWORD_RESETS, accountId.toString())) {
            passwordResets.createLink(accountId).map(this::resetPassword).ifPresent(emailSender::send);
        }
    }

    @Async
    @TransactionalEventListener
    void on(PasswordChanged event) {
        accounts.findById(event.accountId()).map(this::passwordChanged).ifPresent(emailSender::send);
    }

    @Async
    @TransactionalEventListener
    void on(GoogleLoginAdded event) {
        accounts.findById(event.accountId()).map(this::googleLoginAdded).ifPresent(emailSender::send);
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

    private EmailMessage alreadyHasAccount(Account account) {
        return new EmailMessage(
                account.email(),
                "You already have an account",
                List.of(
                        "Someone tried to sign up for VeryPlace with this email address, but you already have an account. If it was you, log in.",
                        "If you forgot your password, you can choose a new one on the login page.",
                        "If it was not you, you can ignore this email. Nothing has changed in your account."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }

    private EmailMessage resetPassword(EmailLink link) {
        return new EmailMessage(
                link.email(),
                "Choose a new password",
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

    private EmailMessage googleLoginAdded(Account account) {
        return new EmailMessage(
                account.email(),
                "Google login was added",
                List.of(
                        "Someone logged in to your VeryPlace account with the Google account of this email address. If it was you, you can now log in with Google or with your password.",
                        "If it was not you, someone else may be able to use your Google account. Change the password of your Google account first."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }
}
