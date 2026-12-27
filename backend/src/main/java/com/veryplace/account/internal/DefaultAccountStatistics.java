package com.veryplace.account.internal;

import com.veryplace.account.AccountNumbers;
import com.veryplace.account.AccountStatistics;
import com.veryplace.account.internal.persistence.AccountCounts;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.common.LoginSessions;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultAccountStatistics implements AccountStatistics {

    /** Every email change confirms an account again, but an old account is not a new user. */
    private static final Duration TIME_TO_CONFIRM = Duration.ofDays(7);

    private final AccountRepository accounts;
    private final LoginSessions sessions;

    @Override
    @Transactional(readOnly = true)
    public AccountNumbers count(Instant since) {
        AccountCounts counts = accounts.countByStatus(since);

        return new AccountNumbers(
                counts.active(),
                counts.newActive(),
                sessions.countAccounts(),
                counts.waiting(),
                counts.blocked(),
                counts.deleted());
    }

    @Override
    @Transactional(readOnly = true)
    public long countNew(Instant from, Instant to) {
        return accounts.countConfirmed(from, to, from.minus(TIME_TO_CONFIRM));
    }
}
