package com.veryplace.account.internal.block;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.shared.OpenAccess;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stops an account that breaks our rules. Nothing in it is deleted, so it works like before after {@link #unblock}.
 *
 * <p>Shared links stop by themselves, because {@link com.veryplace.account.AccountService#findById} does not find a
 * blocked account.
 */
@Service
@RequiredArgsConstructor
public class AccountBlockService {

    private final AccountRepository accounts;
    private final BlockExplanation explanation;
    private final OpenAccess openAccess;
    private final SecurityHistory history;
    private final ApplicationEventPublisher events;

    @Transactional
    public void block(UUID accountId, AccountBlockReason reason) {
        AccountEntity account = findAndLock(accountId);

        if (!account.canBeBlocked()) {
            throw new UserChangedException();
        }

        account.block(reason);
        openAccess.close(accountId);

        history.recordOurChange(accountId, SecurityEventKind.ACCOUNT_BLOCKED);
        events.publishEvent(new AccountBlocked(accountId));
    }

    @Transactional
    public void unblock(UUID accountId) {
        AccountEntity account = findAndLock(accountId);

        if (!account.isBlocked()) {
            throw new UserChangedException();
        }

        account.unblock();

        history.recordOurChange(accountId, SecurityEventKind.ACCOUNT_UNBLOCKED);
        events.publishEvent(new AccountUnblocked(accountId));
    }

    /** Call it only for a user who has proved that the account is theirs. */
    public void refuseWhenBlocked(AccountEntity account) {
        if (account.isBlocked()) {
            throw new AccountBlockedException(String.join(" ", explanation.forReason(account.getBlockReason())));
        }
    }

    private AccountEntity findAndLock(UUID accountId) {
        return accounts.findAndLockById(accountId).orElseThrow(UserNotFoundException::new);
    }
}
