package com.veryplace.account.internal;

import com.veryplace.account.AccountNumbers;
import com.veryplace.account.AccountStatistics;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.common.LoginSessions;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultAccountStatistics implements AccountStatistics {

    private final AccountRepository accounts;
    private final LoginSessions sessions;

    @Override
    @Transactional(readOnly = true)
    public AccountNumbers count(Instant since) {
        return new AccountNumbers(
                accounts.countByEmailVerifiedAtIsNotNullAndDeletedAtIsNull(),
                accounts.countByEmailVerifiedAtIsNotNullAndDeletedAtIsNullAndCreatedAtAfter(since),
                sessions.countAccounts(),
                accounts.countByEmailVerifiedAtIsNullAndDeletedAtIsNull(),
                accounts.countByDeletedAtIsNotNull());
    }
}
