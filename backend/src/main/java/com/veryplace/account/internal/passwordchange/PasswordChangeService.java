package com.veryplace.account.internal.passwordchange;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.EmailChangeRepository;
import com.veryplace.account.internal.persistence.PasswordResetRepository;
import com.veryplace.account.internal.persistence.SecurityEventKind;
import com.veryplace.account.internal.shared.CurrentPasswords;
import com.veryplace.account.internal.shared.NewPasswords;
import com.veryplace.account.internal.shared.SecurityHistory;
import com.veryplace.common.LoginSessions;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Lets a user who is logged in choose a new password. For a forgotten one, see "passwordreset". */
@Service
@RequiredArgsConstructor
class PasswordChangeService {

    private final PasswordResetRepository resets;
    private final EmailChangeRepository emailChanges;
    private final CurrentPasswords currentPasswords;
    private final NewPasswords newPasswords;
    private final LoginSessions sessions;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /** Saves the new password and logs the user out everywhere, also on this browser. */
    public void change(UUID accountId, String currentPassword, String newPassword) {
        AccountEntity checked = currentPasswords.check(accountId, currentPassword);

        if (newPassword.equals(currentPassword)) {
            throw new SamePasswordException();
        }

        String newHash = newPasswords.checkAndHash(newPassword);
        transaction.executeWithoutResult(_ -> save(checked, newHash));
    }

    // All of this happens together or not at all. A new password with the old logins still open would not be safe.
    private void save(AccountEntity checked, String newHash) {
        AccountEntity account = currentPasswords.lockAndCheckAgain(checked);
        UUID accountId = account.getId();

        account.changePassword(newHash);
        // Someone else may have asked for these links and may be able to read them.
        resets.deleteById(accountId);
        emailChanges.deleteById(accountId);
        sessions.endAll(accountId);

        history.record(accountId, SecurityEventKind.PASSWORD_CHANGED);
        events.publishEvent(new PasswordChangedInSettings(accountId));
    }
}
