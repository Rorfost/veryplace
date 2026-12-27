package com.veryplace.account.internal.deletion;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.UsernameRepository;
import com.veryplace.account.internal.shared.AccountDeletedException;
import com.veryplace.account.internal.shared.CurrentPasswords;
import com.veryplace.account.internal.shared.OpenAccess;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** Lets a user delete the account. All data stays for 30 days, so {@link AccountRestoreService} can bring it back. */
@Service
@RequiredArgsConstructor
public class AccountDeletionService {

    private final AccountRepository accounts;
    private final UsernameRepository usernames;
    private final CurrentPasswords currentPasswords;
    private final OpenAccess openAccess;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transaction;

    /**
     * Deletes the account and logs the user out everywhere, also on this browser.
     *
     * @return the moment until which the owner can restore the account
     */
    public Instant delete(UUID accountId, DeleteAccountRequest request) {
        if (request.currentPassword() == null) {
            return transaction.execute(_ -> delete(lockAndCheckUsername(accountId, request.username())));
        }

        AccountEntity checked = currentPasswords.check(accountId, request.currentPassword());

        return transaction.execute(_ -> delete(currentPasswords.lockAndCheckAgain(checked)));
    }

    /** Only for people who log in with Google. Everyone can see a username, so it never replaces a password. */
    private AccountEntity lockAndCheckUsername(UUID accountId, String username) {
        AccountEntity account = accounts.findAndLockById(accountId)
                .filter(AccountEntity::isUsable)
                .orElseThrow(AccountDeletedException::new);

        if (account.getPasswordHash() != null) {
            throw new WrongCurrentPasswordException();
        }

        usernames
                .findCurrent(accountId)
                .filter(current -> current.getUsername().equals(username))
                .orElseThrow(WrongUsernameException::new);

        return account;
    }

    private Instant delete(AccountEntity account) {
        UUID accountId = account.getId();

        account.delete();
        openAccess.close(accountId);

        history.record(accountId, SecurityEventKind.ACCOUNT_DELETED);
        events.publishEvent(new AccountDeleted(accountId));

        return account.getRestorableUntil();
    }

    /** The admin deletes the account. It can come back like every other deleted account. */
    @Transactional
    public void deleteByUs(UUID accountId) {
        AccountEntity account = accounts.findAndLockById(accountId).orElseThrow(UserNotFoundException::new);

        if (account.isDeleted()) {
            throw new UserChangedException();
        }

        account.delete();
        openAccess.close(accountId);

        history.recordOurChange(accountId, SecurityEventKind.ACCOUNT_DELETED_BY_US);
        events.publishEvent(new AccountDeletedByUs(accountId));
    }
}
