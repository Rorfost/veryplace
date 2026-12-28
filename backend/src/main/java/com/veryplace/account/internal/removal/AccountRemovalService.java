package com.veryplace.account.internal.removal;

import com.veryplace.account.AccountDataRemover;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.common.LoginSessions;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Removes accounts for good, with everything in them. Nobody can bring them back.
 *
 * <p>Everything goes in one transaction. So nobody can take the username while an old link with it still works.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountRemovalService {

    private static final String JOB = "delete-old-accounts";

    /** Somebody else may have typed the email, and its owner must be able to use it. */
    private static final Duration TIME_TO_CONFIRM = Duration.ofDays(7);

    private static final int AT_ONCE = 1000;

    private final AccountRepository accounts;
    private final List<AccountDataRemover> removers;
    private final LoginSessions sessions;
    private final DueWork dueWork;
    private final TransactionTemplate transaction;

    @BackgroundJob(JOB)
    public void removeOld() {
        dueWork.run(JOB, accounts.findDueForRemoval(deletedUntil(), unconfirmedSince(), AT_ONCE), this::removeIfDue);
    }

    /** The admin does not wait for the 30 days. Only for an account that is deleted already. */
    @Transactional
    public void removeByUs(UUID accountId) {
        AccountEntity account = accounts.findAndLockById(accountId).orElseThrow(UserNotFoundException::new);

        if (!account.isDeleted()) {
            throw new UserChangedException();
        }

        remove(account);
    }

    private void removeIfDue(UUID accountId) {
        // When the owner restores or confirms the account right now, this waits and then finds nothing.
        transaction.executeWithoutResult(
                _ -> accounts.findAndLockDueForRemoval(accountId, deletedUntil(), unconfirmedSince())
                        .ifPresent(this::remove));
    }

    private void remove(AccountEntity account) {
        UUID accountId = account.getId();

        sessions.endAll(accountId);
        removers.forEach(remover -> remover.removeAll(accountId));

        // The database deletes the rest of this module with it, such as the usernames and the settings.
        accounts.delete(account);

        log.info("An account is removed for good, accountId={}", accountId);
    }

    private static Instant deletedUntil() {
        return Instant.now().minus(AccountEntity.TIME_TO_RESTORE);
    }

    private static Instant unconfirmedSince() {
        return Instant.now().minus(TIME_TO_CONFIRM);
    }
}
