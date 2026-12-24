package com.veryplace.account.internal.signup;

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
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tells the owner of an account that someone tried to sign up with the same email. */
@Component
@RequiredArgsConstructor
class SignUpEmails {

    private static final String LOGIN_PAGE = "/login";

    // Protects the inbox of a person whose email address a stranger types again and again.
    private static final RateLimit REPEATED_SIGN_UPS = new RateLimit("repeated-sign-up-email", 3, Duration.ofDays(1));

    private final AccountService accounts;
    private final EmailSender emailSender;
    private final RateLimiter rateLimiter;
    private final FrontendProperties frontend;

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
}
