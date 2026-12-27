package com.veryplace.account.internal.emailchange;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.internal.deletion.AccountRestoreService;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.EmailChangeRepository;
import com.veryplace.account.internal.persistence.EmailUndoEntity;
import com.veryplace.account.internal.persistence.EmailUndoRepository;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Gives the account back when someone else changed its email.
 *
 * <p>"Forgot password" would not help the owner, because that link goes to the new address.
 */
@Service
@RequiredArgsConstructor
class EmailUndoService {

    /** The email cannot change again in this time. Otherwise a second change would replace the link for the owner. */
    private static final Duration LINK_LIFETIME = Duration.ofDays(7);

    private final AccountRepository accounts;
    private final EmailUndoRepository undos;
    private final EmailChangeRepository changes;
    private final PasswordResetRepository resets;
    private final EmailAddresses addresses;
    private final AccountRestoreService restores;
    private final NewPasswords newPasswords;
    private final LoginSessions sessions;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /** Remembers what the account had until now. Nobody sees the first code, we make a new one for the email. */
    @Transactional
    void remember(AccountEntity account) {
        undos.save(newUndo(account.getId(), account.getEmail(), account.getGoogleId(), EmailLinkTokens.create()));
    }

    /** Creates the code for the email. Empty when the change was already undone. */
    @Transactional
    Optional<EmailLink> createLink(UUID accountId) {
        accounts.findAndLockById(accountId);

        return undos.findById(accountId).map(undo -> {
            String token = EmailLinkTokens.create();
            undos.save(newUndo(accountId, undo.getOldEmail(), undo.getOldGoogleId(), token));

            return new EmailLink(undo.getOldEmail(), token);
        });
    }

    /** Brings the old email back, saves a new password and logs out everyone. */
    public void undo(String token, String newPassword) {
        byte[] tokenHash = EmailLinkTokens.hash(token);

        // Look at the link first, so nobody can start the slow password check without one.
        UUID accountId = undos.findAccountIdByTokenHash(tokenHash).orElseThrow(InvalidUndoLinkException::new);
        findValidLink(accountId, tokenHash);

        String passwordHash = newPasswords.checkAndHash(newPassword);

        try {
            transaction.executeWithoutResult(_ -> takeBack(accountId, tokenHash, passwordHash));
        } catch (DataIntegrityViolationException exception) {
            // Someone signed up with the old address a moment ago. Now we can find that account.
            transaction.executeWithoutResult(_ -> takeBack(accountId, tokenHash, passwordHash));
        }
    }

    private void takeBack(UUID accountId, byte[] tokenHash, String passwordHash) {
        AccountEntity account = accounts.findAndLockById(accountId).orElseThrow(InvalidUndoLinkException::new);
        // Look again after the lock, because another request may have used the link.
        EmailUndoEntity undo = findValidLink(accountId, tokenHash);

        if (!addresses.makeFree(undo.getOldEmail())) {
            throw new EmailUsedException();
        }

        String removedEmail = account.getEmail();
        account.undoEmailChange(undo, passwordHash);
        undos.delete(undo);

        // The other person may have asked for these links.
        resets.deleteById(accountId);
        changes.deleteById(accountId);

        sessions.endAll(accountId);
        history.record(accountId, SecurityEventKind.EMAIL_CHANGE_UNDONE);

        // The other person may also have deleted the account. Our email about that went to the wrong address. A blocked
        // account stays deleted, but its owner can write to us with the old address now.
        if (account.canBeRestored()) {
            restores.restore(account);
        }

        events.publishEvent(new EmailChangeUndone(removedEmail));
    }

    private EmailUndoEntity findValidLink(UUID accountId, byte[] tokenHash) {
        return undos.findById(accountId)
                .filter(link -> link.accepts(tokenHash))
                .orElseThrow(InvalidUndoLinkException::new);
    }

    private static EmailUndoEntity newUndo(UUID accountId, String oldEmail, String oldGoogleId, String token) {
        return new EmailUndoEntity(accountId, oldEmail, oldGoogleId, EmailLinkTokens.hash(token), LINK_LIFETIME);
    }
}
