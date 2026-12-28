package com.veryplace.account.internal.shared;

import com.veryplace.account.errors.NoPasswordException;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Use it before every change that could lock the owner out. The login alone is not enough on an open laptop. */
@Component
@RequiredArgsConstructor
public class CurrentPasswords {

    /** Only wrong ones count. All features share these tries. Otherwise each one would give more of them to someone who guesses. */
    private static final RateLimit TRIES = new RateLimit("current-password", 10, Duration.ofMinutes(15));

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final RateLimiter rateLimiter;

    /**
     * Refuses a wrong password. This is slow, so call it before a transaction starts.
     *
     * @return the account at this moment. Call {@link #lockAndCheckAgain} before you change it
     */
    public AccountEntity check(UUID accountId, String currentPassword) {
        rateLimiter.check(TRIES, accountId.toString());

        AccountEntity account = accounts.findUsableById(accountId).orElseThrow(AccountDeletedException::new);

        if (account.getPasswordHash() == null) {
            throw new NoPasswordException();
        }

        if (!passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new WrongCurrentPasswordException();
        }

        rateLimiter.giveBack(TRIES, accountId.toString());

        return account;
    }

    /** Locks the account. The user may have chosen another password on another device since the first check. */
    public AccountEntity lockAndCheckAgain(AccountEntity checked) {
        AccountEntity account = accounts.findAndLockById(checked.getId())
                .filter(AccountEntity::isUsable)
                .orElseThrow(AccountDeletedException::new);

        if (!checked.getPasswordHash().equals(account.getPasswordHash())) {
            throw new WrongCurrentPasswordException();
        }

        return account;
    }
}
