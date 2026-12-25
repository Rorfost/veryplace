package com.veryplace.account.internal.emailchange;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.EmailChangeEntity;
import com.veryplace.account.internal.persistence.EmailChangeRepository;
import com.veryplace.account.internal.persistence.EmailUndoEntity;
import com.veryplace.account.internal.persistence.EmailUndoRepository;
import com.veryplace.account.internal.persistence.PasswordResetRepository;
import com.veryplace.account.internal.persistence.SecurityEventKind;
import com.veryplace.account.internal.shared.AccountDeletedException;
import com.veryplace.account.internal.shared.CurrentPasswords;
import com.veryplace.account.internal.shared.EmailLink;
import com.veryplace.account.internal.shared.EmailLinkTokens;
import com.veryplace.account.internal.shared.SecurityHistory;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Gives an account a new email. The old one stays until the user opens a link in the new inbox.
 *
 * <p>The link works only for a user who is logged in to the same account. After a typing mistake, a stranger gets the
 * link, and could otherwise take over the account.
 */
@Service
@RequiredArgsConstructor
class EmailChangeService {

    private static final Duration LINK_LIFETIME = Duration.ofHours(24);

    private static final RateLimit LINKS_TO_ONE_ADDRESS = new RateLimit("email-change-link", 1, Duration.ofMinutes(1));

    /** Protects the inboxes of strangers, because a user can type any address. */
    private static final RateLimit LINKS = new RateLimit("email-change-links", 10, Duration.ofDays(1));

    private final AccountRepository accounts;
    private final EmailChangeRepository changes;
    private final EmailUndoRepository undos;
    private final PasswordResetRepository resets;
    private final CurrentPasswords currentPasswords;
    private final EmailAddresses addresses;
    private final EmailUndoService emailUndos;
    private final RateLimiter rateLimiter;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    @Transactional(readOnly = true)
    public EmailChangeResponse show(UUID accountId) {
        String newEmail = changes.findById(accountId)
                .filter(change -> !change.isExpired())
                .map(EmailChangeEntity::getNewEmail)
                .orElse(null);

        Instant nextChangeAt = undos.findById(accountId)
                .filter(undo -> !undo.isExpired())
                .map(EmailUndoEntity::getExpiresAt)
                .orElse(null);

        return new EmailChangeResponse(newEmail, nextChangeAt);
    }

    /**
     * Saves the new email and sends a link to it.
     *
     * <p>The caller cannot see whether another account already uses the address. Only its owner learns it, by email.
     */
    public void request(UUID accountId, String newEmail, String currentPassword) {
        AccountEntity checked = currentPasswords.check(accountId, currentPassword);

        if (checked.hasEmail(newEmail)) {
            throw new SameEmailException();
        }

        EmailChangeEntity change = newChange(accountId, newEmail, EmailLinkTokens.create());
        rateLimiter.check(LINKS_TO_ONE_ADDRESS, accountId + " " + change.getNewEmail());
        rateLimiter.check(LINKS, accountId.toString());

        transaction.executeWithoutResult(_ -> save(checked, change));
    }

    // Nobody sees the first code. We make the real one when we send the email.
    private void save(AccountEntity checked, EmailChangeEntity change) {
        UUID accountId = currentPasswords.lockAndCheckAgain(checked).getId();

        if (undos.findById(accountId).filter(undo -> !undo.isExpired()).isPresent()) {
            throw new EmailChangedRecentlyException();
        }

        changes.save(change);

        history.record(accountId, SecurityEventKind.EMAIL_CHANGE_REQUESTED);
        events.publishEvent(new EmailChangeRequested(accountId));
    }

    @Transactional
    public void cancel(UUID accountId) {
        changes.deleteById(accountId);
    }

    /** The account that already uses the new email. Empty when the user can have it. */
    @Transactional(readOnly = true)
    Optional<AccountEntity> findOwnerOfNewEmail(UUID accountId) {
        return changes.findById(accountId)
                .flatMap(change -> accounts.findByEmail(change.getNewEmail()))
                .filter(owner -> !owner.isWaitingForVerification());
    }

    /** Creates the code for the email. Empty when the user canceled the change in the meantime. */
    @Transactional
    Optional<EmailLink> createLink(UUID accountId) {
        accounts.findAndLockById(accountId);

        return changes.findById(accountId).map(change -> {
            String token = EmailLinkTokens.create();
            changes.save(newChange(accountId, change.getNewEmail(), token));

            return new EmailLink(change.getNewEmail(), token);
        });
    }

    /** The account gets the new email. All logins stay, because the password is still the same. */
    public void confirm(UUID accountId, String token) {
        byte[] tokenHash = EmailLinkTokens.hash(token);

        UUID ownerId = changes.findAccountIdByTokenHash(tokenHash).orElseThrow(InvalidEmailChangeLinkException::new);

        if (!ownerId.equals(accountId)) {
            throw new LinkOfAnotherAccountException();
        }

        try {
            transaction.executeWithoutResult(_ -> changeEmail(accountId, tokenHash));
        } catch (DataIntegrityViolationException exception) {
            // Someone else got this address a moment ago. Now we can find that account.
            transaction.executeWithoutResult(_ -> changeEmail(accountId, tokenHash));
        }
    }

    private void changeEmail(UUID accountId, byte[] tokenHash) {
        AccountEntity account = accounts.findAndLockById(accountId)
                .filter(found -> !found.isDeleted())
                .orElseThrow(AccountDeletedException::new);

        // Look again after the lock, because another request may have used or replaced the link.
        EmailChangeEntity change = changes.findById(accountId)
                .filter(link -> link.accepts(tokenHash))
                .orElseThrow(InvalidEmailChangeLinkException::new);

        if (!addresses.makeFree(change.getNewEmail())) {
            throw new InvalidEmailChangeLinkException();
        }

        emailUndos.remember(account);
        account.changeEmail(change.getNewEmail());
        changes.delete(change);
        // This link is in the old inbox, which may not belong to the user any more.
        resets.deleteById(accountId);

        history.record(accountId, SecurityEventKind.EMAIL_CHANGED);
        events.publishEvent(new EmailChanged(accountId));
    }

    /** Runs in every copy of the backend. The addresses are private, so we keep them only as long as a link works. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void deleteExpired() {
        Instant now = Instant.now();

        changes.deleteExpired(now);
        undos.deleteExpired(now);
    }

    private static EmailChangeEntity newChange(UUID accountId, String newEmail, String token) {
        return new EmailChangeEntity(accountId, newEmail, EmailLinkTokens.hash(token), LINK_LIFETIME);
    }
}
