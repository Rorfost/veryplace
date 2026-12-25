package com.veryplace.account.internal.emailchange;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.shared.EmailLink;
import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends the links to confirm a new email and to undo the change.
 *
 * <p>No email shows the other address. The new one may belong to a stranger after a typing mistake, and later someone
 * else may read the old inbox.
 */
@Component
@RequiredArgsConstructor
class EmailChangeEmails {

    // The part after "#" stays in the browser, so the code never reaches the logs of a server.
    private static final String CONFIRM_PAGE = "/confirm-new-email#token=";
    private static final String UNDO_PAGE = "/undo-email-change#token=";

    private static final String LOGIN_PAGE = "/login";
    private static final String FORGOT_PASSWORD_PAGE = "/forgot-password";

    // Protects the inbox of a person whose email address strangers type again and again.
    private static final RateLimit USED_ADDRESS = new RateLimit("used-address-email", 3, Duration.ofDays(1));

    private final EmailChangeService changes;
    private final EmailUndoService undos;
    private final EmailSender emailSender;
    private final RateLimiter rateLimiter;
    private final FrontendProperties frontend;

    // This runs in the background. Otherwise the time of the answer could show that the address is already used.
    @Async
    @TransactionalEventListener
    void on(EmailChangeRequested event) {
        UUID accountId = event.accountId();
        Optional<AccountEntity> owner = changes.findOwnerOfNewEmail(accountId);

        if (owner.isPresent()) {
            tellOwner(owner.get());
        } else {
            changes.createLink(accountId).map(this::confirmNewEmail).ifPresent(emailSender::send);
        }
    }

    @Async
    @TransactionalEventListener
    void on(EmailChanged event) {
        undos.createLink(event.accountId()).map(this::emailChanged).ifPresent(emailSender::send);
    }

    @Async
    @TransactionalEventListener
    void on(EmailChangeUndone event) {
        emailSender.send(changeUndone(event.removedEmail()));
    }

    private void tellOwner(AccountEntity owner) {
        if (!owner.isDeleted()
                && rateLimiter.tryOnce(USED_ADDRESS, owner.getId().toString())) {
            emailSender.send(alreadyHasAccount(owner.getEmail()));
        }
    }

    private EmailMessage confirmNewEmail(EmailLink link) {
        return new EmailMessage(
                link.email(),
                "Confirm your new email",
                List.of(
                        "Someone wants to use this email address for their VeryPlace account. If it was you, open the link in a browser where you are logged in, and confirm it.",
                        "The link works once, and only for 24 hours. Until then, your account keeps its old email.",
                        "If it was not you, you can ignore this email."),
                new EmailButton("Confirm new email", frontend.addressOf(CONFIRM_PAGE + link.token())));
    }

    private EmailMessage alreadyHasAccount(String email) {
        return new EmailMessage(
                email,
                "You already have an account",
                List.of(
                        "Someone wants to use this email address for another VeryPlace account, but you already have an account with it. If it was you, log in with this address.",
                        "If it was not you, you can ignore this email. Nothing has changed in your account."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }

    private EmailMessage emailChanged(EmailLink link) {
        return new EmailMessage(
                link.email(),
                "Your email address was changed",
                List.of(
                        "Your VeryPlace account now uses another email address. If it was you, you can ignore this email.",
                        "If it was not you, someone else can open your account. Take it back now: you choose a new password, your account uses this address again, and everyone else is logged out.",
                        "The link works once, and only for 7 days."),
                new EmailButton("Take your account back", frontend.addressOf(UNDO_PAGE + link.token())));
    }

    private EmailMessage changeUndone(String removedEmail) {
        return new EmailMessage(
                removedEmail,
                "Your email change was undone",
                List.of(
                        "Someone used the link that we sent to the old email address of your VeryPlace account. The account uses the old address again, it has a new password, and all devices were logged out.",
                        "If it was not you, someone else can read the emails of your old address. First change the password of that email account. Then choose a new VeryPlace password with the old address."),
                new EmailButton("Choose a new password", frontend.addressOf(FORGOT_PASSWORD_PAGE)));
    }
}
