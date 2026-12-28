package com.veryplace.account.internal.deletion;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.SupportProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Sends the link to restore a deleted account. */
@Component
@RequiredArgsConstructor
class AccountDeletionEmails {

    // The part after "#" stays in the browser, so the code never reaches the logs of a server.
    private static final String RESTORE_PAGE = "/restore-account#token=";

    private static final String LOGIN_PAGE = "/login";
    private static final String DELETED_BY_US = "We deleted your account";

    /** Such as "24 January 2027". Each day begins here last, so "before" this day is right for users everywhere. */
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.UK).withZone(ZoneOffset.ofHours(-12));

    // Protects the inbox of a person whose email address a stranger types again and again.
    private static final RateLimit NEW_LINKS = new RateLimit("account-restore-email", 10, Duration.ofDays(1));

    private final AccountRepository accounts;
    private final AccountRestoreService restores;
    private final EmailSender emailSender;
    private final RateLimiter rateLimiter;
    private final FrontendProperties frontend;
    private final SupportProperties support;

    @Async
    @TransactionalEventListener
    void on(AccountDeleted event) {
        restores.createLink(event.accountId()).map(this::accountDeleted).ifPresent(emailSender::send);
    }

    @Async
    @TransactionalEventListener
    void on(AccountDeletedByUs event) {
        Optional<RestoreLink> restore = restores.createLink(event.accountId());

        if (restore.isPresent()) {
            emailSender.send(deletedByUs(restore.get()));
        } else {
            // The owner of a blocked account cannot restore it.
            accounts.findById(event.accountId())
                    .filter(account -> account.isDeleted() && account.isBlocked())
                    .map(this::blockedAccountDeletedByUs)
                    .ifPresent(emailSender::send);
        }
    }

    @Async
    @TransactionalEventListener
    void on(AccountRestoredByUs event) {
        accounts.findUsableById(event.accountId()).map(this::restoredByUs).ifPresent(emailSender::send);
    }

    @Async
    @TransactionalEventListener
    void on(RestoreLinkRequested event) {
        UUID accountId = event.accountId();

        // Count only emails that we send. Create the link last, because it stops the old link.
        if (restores.needsNewLink(accountId) && rateLimiter.tryOnce(NEW_LINKS, accountId.toString())) {
            restores.createLink(accountId).map(this::newRestoreLink).ifPresent(emailSender::send);
        }
    }

    private EmailMessage accountDeleted(RestoreLink restore) {
        return new EmailMessage(
                restore.link().email(),
                "Your account was deleted",
                List.of(
                        "Your VeryPlace account was deleted, and all devices were logged out.",
                        "Did you change your mind? You can restore your account before %s. After that, we remove all your data, and nobody can bring it back."
                                .formatted(DAY.format(restore.validUntil())),
                        "If it was not you, someone else was in your account. Restore it now, and then choose a new password with \"Forgot password?\" on the login page."),
                restoreButton(restore));
    }

    private EmailMessage deletedByUs(RestoreLink restore) {
        return new EmailMessage(
                restore.link().email(),
                DELETED_BY_US,
                List.of(
                        "Our team deleted your VeryPlace account, and all devices were logged out. If you asked us for it, you do not need to do anything.",
                        "Do you want to keep it? You can restore your account before %s. After that, we remove all your data, and nobody can bring it back."
                                .formatted(DAY.format(restore.validUntil()))),
                restoreButton(restore));
    }

    private EmailMessage blockedAccountDeletedByUs(AccountEntity account) {
        String help = support.hasEmail()
                ? "If you think this is a mistake, write to %s before that.".formatted(support.email())
                : "You can also go to a court.";

        return new EmailMessage(
                account.getEmail(),
                DELETED_BY_US,
                List.of(
                        "Our team deleted your VeryPlace account, because it was blocked. We remove all its data on %s."
                                .formatted(DAY.format(account.getRestorableUntil())),
                        help),
                null);
    }

    private EmailMessage restoredByUs(AccountEntity account) {
        return new EmailMessage(
                account.getEmail(),
                "Your account is back",
                List.of("Our team restored your VeryPlace account. You can log in, and everything is there again."),
                new EmailButton("Log in", frontend.addressOf(LOGIN_PAGE)));
    }

    private EmailMessage newRestoreLink(RestoreLink restore) {
        return new EmailMessage(
                restore.link().email(),
                "Restore your account",
                List.of(
                        "Someone tried to use the VeryPlace account with this email address, but the account was deleted.",
                        "If it was you, you can restore the account before %s. After that, we remove all its data. Only the link in our newest email works."
                                .formatted(DAY.format(restore.validUntil())),
                        "If it was not you, you can ignore this email. The account stays deleted."),
                restoreButton(restore));
    }

    private EmailButton restoreButton(RestoreLink restore) {
        return new EmailButton(
                "Restore my account",
                frontend.addressOf(RESTORE_PAGE + restore.link().token()));
    }
}
