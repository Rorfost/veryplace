package com.veryplace.account.internal.passwordreset;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.deletion.AccountRestoreService;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.EmailChangeRepository;
import com.veryplace.account.internal.persistence.EmailVerificationRepository;
import com.veryplace.account.internal.persistence.PasswordResetEntity;
import com.veryplace.account.internal.persistence.PasswordResetRepository;
import com.veryplace.account.internal.shared.EmailLink;
import com.veryplace.account.internal.shared.EmailLinkTokens;
import com.veryplace.account.internal.shared.NewPasswords;
import com.veryplace.account.internal.shared.SecurityHistory;
import com.veryplace.common.LoginSessions;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Lets a user who forgot the password choose a new one, with a link that we send by email. */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    // Shorter than the link to confirm an email, because this one opens the whole account.
    private static final Duration LINK_LIFETIME = Duration.ofHours(1);
    private static final Duration TIME_BETWEEN_LINKS = Duration.ofMinutes(1);

    private final AccountRepository accounts;
    private final PasswordResetRepository resets;
    private final EmailVerificationRepository verifications;
    private final EmailChangeRepository emailChanges;
    private final NewPasswords newPasswords;
    private final AccountRestoreService restores;
    private final LoginSessions sessions;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /**
     * Sends a link to the email of the account. The owner of a deleted account gets a link to restore it, and can choose
     * a new password after that.
     *
     * <p>A blocked account gets no link. The answer does not mention it, because everybody can type an email. The owner
     * already has an email about the block.
     */
    @Transactional
    void requestLink(String email) {
        AccountEntity account =
                accounts.findByEmail(email).filter(found -> !found.isGone()).orElseThrow(NoAccountException::new);

        if (account.isDeleted()) {
            restores.requestLink(account.getId());
        } else {
            events.publishEvent(new PasswordResetRequested(account.getId()));
        }
    }

    /** The admin sends the link, for example because the user cannot find the way. The normal limits still count. */
    @Transactional
    public void sendLinkByUs(UUID accountId) {
        AccountEntity account = accounts.findById(accountId).orElseThrow(UserNotFoundException::new);

        if (!account.isUsable()) {
            throw new UserChangedException();
        }

        events.publishEvent(new PasswordResetRequested(accountId));
    }

    @Transactional(readOnly = true)
    boolean needsNewLink(UUID accountId) {
        return accounts.findUsableById(accountId).isPresent() && !hasNewLink(accountId);
    }

    /** Creates a new link. Empty when nobody can use the account, or when it got a link less than a minute ago. */
    @Transactional
    Optional<EmailLink> createLink(UUID accountId) {
        Optional<AccountEntity> account = accounts.findAndLockById(accountId).filter(AccountEntity::isUsable);

        if (account.isEmpty() || hasNewLink(accountId)) {
            return Optional.empty();
        }

        String token = EmailLinkTokens.create();
        resets.save(new PasswordResetEntity(accountId, EmailLinkTokens.hash(token), LINK_LIFETIME));

        return Optional.of(new EmailLink(account.get().getEmail(), token));
    }

    /** Saves the new password and logs the user out everywhere. The link keeps working if the password is refused. */
    public void reset(String token, String newPassword) {
        byte[] tokenHash = EmailLinkTokens.hash(token);

        // Look at the link first, so nobody can start the slow password check without one.
        UUID accountId = resets.findAccountIdByTokenHash(tokenHash).orElseThrow(InvalidResetLinkException::new);
        findValidLink(accountId, tokenHash);

        String passwordHash = newPasswords.checkAndHash(newPassword);

        transaction.executeWithoutResult(_ -> save(accountId, tokenHash, passwordHash));
    }

    // All of this happens together or not at all. A new password with the old logins still open would not be safe.
    private void save(UUID accountId, byte[] tokenHash, String passwordHash) {
        AccountEntity account = accounts.findAndLockById(accountId)
                .filter(AccountEntity::isUsable)
                .orElseThrow(InvalidResetLinkException::new);

        // Look again after the lock, because another request may have used or replaced the link.
        PasswordResetEntity link = findValidLink(accountId, tokenHash);

        account.resetPassword(passwordHash);
        resets.delete(link);
        // The email is confirmed now, so an older link for that has no use.
        verifications.deleteById(accountId);
        // Someone else may have asked for a new email with the old password.
        emailChanges.deleteById(accountId);

        sessions.endAll(accountId);

        history.record(accountId, SecurityEventKind.PASSWORD_RESET);
        events.publishEvent(new PasswordChanged(accountId));
    }

    private PasswordResetEntity findValidLink(UUID accountId, byte[] tokenHash) {
        return resets.findById(accountId)
                .filter(link -> link.accepts(tokenHash))
                .orElseThrow(InvalidResetLinkException::new);
    }

    private boolean hasNewLink(UUID accountId) {
        return resets.findById(accountId)
                .filter(link -> link.isYoungerThan(TIME_BETWEEN_LINKS))
                .isPresent();
    }
}
