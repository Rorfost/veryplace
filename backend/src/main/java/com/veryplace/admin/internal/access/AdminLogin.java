package com.veryplace.admin.internal.access;

import com.veryplace.account.AccountSecurity;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** The second check of the admin, after the normal login: the password again, and a code from the phone. */
@Service
class AdminLogin {

    /** Only wrong tries count. Somebody who knows the password would need more than 40 years to guess a code. */
    private static final RateLimit WRONG_TRIES = new RateLimit("admin-login", 20, Duration.ofDays(1));

    /** Longer than a code works, so nobody can use one again that they saw on the screen. */
    private static final RateLimit USES_OF_A_CODE = new RateLimit("admin-code", 1, Duration.ofMinutes(2));

    private final AccountSecurity accounts;
    private final RateLimiter rateLimiter;
    private final AuthenticatorCodes codes;

    AdminLogin(AdminProperties settings, AccountSecurity accounts, RateLimiter rateLimiter) {
        this.accounts = accounts;
        this.rateLimiter = rateLimiter;
        this.codes = new AuthenticatorCodes(settings.codeKey());
    }

    /** Never says which of the two was wrong. */
    void check(UUID accountId, String password, String code) {
        rateLimiter.check(WRONG_TRIES, accountId.toString());

        boolean isPasswordRight = accounts.isCurrentPassword(accountId, password);
        OptionalLong number = codes.findNumber(code, Instant.now());

        if (!isPasswordRight
                || number.isEmpty()
                || !rateLimiter.tryOnce(USES_OF_A_CODE, accountId + " " + number.getAsLong())) {
            throw new WrongAdminLoginException();
        }

        rateLimiter.giveBack(WRONG_TRIES, accountId.toString());
        accounts.recordAdminAreaOpened(accountId);
    }
}
