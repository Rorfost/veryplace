package com.veryplace.account.internal.passwordchange;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.PasswordResetRepository;
import com.veryplace.account.internal.shared.AccountDeletedException;
import com.veryplace.account.internal.shared.NewPasswords;
import com.veryplace.common.LoginSessions;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Lets a user who is logged in choose a new password. For a forgotten one, see "passwordreset". */
@Service
@RequiredArgsConstructor
class PasswordChangeService {

    private final AccountRepository accounts;
    private final PasswordResetRepository resets;
    private final PasswordEncoder passwordEncoder;
    private final NewPasswords newPasswords;
    private final LoginSessions sessions;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /** Saves the new password and logs the user out everywhere, also on this browser. */
    public void change(UUID accountId, String currentPassword, String newPassword) {
        AccountEntity account =
                accounts.findByIdAndDeletedAtIsNull(accountId).orElseThrow(AccountDeletedException::new);
        String currentHash = account.getPasswordHash();

        if (currentHash == null) {
            throw new NoPasswordException();
        }

        if (!passwordEncoder.matches(currentPassword, currentHash)) {
            throw new WrongCurrentPasswordException();
        }

        if (newPassword.equals(currentPassword)) {
            throw new SamePasswordException();
        }

        String newHash = newPasswords.checkAndHash(newPassword);
        transaction.executeWithoutResult(_ -> save(accountId, currentHash, newHash));
    }

    // All of this happens together or not at all. A new password with the old logins still open would not be safe.
    private void save(UUID accountId, String currentHash, String newHash) {
        AccountEntity account = accounts.findAndLockById(accountId)
                .filter(found -> !found.isDeleted())
                .orElseThrow(AccountDeletedException::new);

        // Look again after the lock, because the user may have chosen another password on another device.
        if (!currentHash.equals(account.getPasswordHash())) {
            throw new WrongCurrentPasswordException();
        }

        account.changePassword(newHash);
        // Someone else may have asked for this link and may be able to read it.
        resets.deleteById(accountId);
        sessions.endAll(accountId);
        events.publishEvent(new PasswordChangedInSettings(accountId));
    }
}
