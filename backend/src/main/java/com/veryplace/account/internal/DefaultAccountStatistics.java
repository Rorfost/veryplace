package com.veryplace.account.internal;

import com.veryplace.account.AccountNumbers;
import com.veryplace.account.AccountStatistics;
import com.veryplace.account.FirstItems;
import com.veryplace.account.internal.persistence.AccountCounts;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.NewUser;
import com.veryplace.common.LoginSessions;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultAccountStatistics implements AccountStatistics {

    /** Every email change confirms an account again, but an old account is not a new user. */
    private static final Duration TIME_TO_CONFIRM = Duration.ofDays(7);

    private static final Duration FIRST_DAY = Duration.ofDays(1);

    private final AccountRepository accounts;
    private final LoginSessions sessions;
    private final List<FirstItems> modules;

    @Override
    @Transactional(readOnly = true)
    public AccountNumbers count(Instant since) {
        AccountCounts counts = accounts.countByStatus(since);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        return new AccountNumbers(
                counts.active(),
                counts.newActive(),
                sessions.countAccounts(),
                accounts.countActiveSince(today),
                accounts.countActiveSince(today.minusDays(6)),
                accounts.countActiveSince(today.minusDays(29)),
                counts.waiting(),
                counts.blocked(),
                counts.deleted());
    }

    @Override
    @Transactional(readOnly = true)
    public long countNew(Instant from, Instant to) {
        return accounts.countConfirmed(from, to, from.minus(TIME_TO_CONFIRM));
    }

    @Override
    @Transactional(readOnly = true)
    public Long countActiveOn(LocalDate day) {
        return accounts.countActiveUsersOn(day);
    }

    @Override
    @Transactional(readOnly = true)
    public long countUsersWhoStarted(LocalDate day) {
        List<NewUser> newUsers = findNewUsers(day);
        List<UUID> ids = newUsers.stream().map(NewUser::id).toList();

        return modules.stream()
                .map(module -> module.findTimes(ids))
                .flatMap(firstItems -> newUsers.stream()
                        .filter(user -> isOnFirstDay(firstItems.get(user.id()), user))
                        .map(NewUser::id))
                .distinct()
                .count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUsersWhoCameBack(LocalDate day) {
        return findNewUsers(day).stream()
                .filter(user ->
                        user.lastActiveOn() != null && user.lastActiveOn().isAfter(day))
                .count();
    }

    private List<NewUser> findNewUsers(LocalDate day) {
        Instant from = day.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        return accounts.findConfirmed(from, to, from.minus(TIME_TO_CONFIRM));
    }

    /** What somebody shared without an account, and kept after the sign-up, is from before the first day. It counts too. */
    private static boolean isOnFirstDay(Instant firstItemAt, NewUser user) {
        return firstItemAt != null && firstItemAt.isBefore(user.confirmedAt().plus(FIRST_DAY));
    }
}
