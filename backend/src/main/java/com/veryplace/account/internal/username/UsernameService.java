package com.veryplace.account.internal.username;

import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.SecurityEventKind;
import com.veryplace.account.internal.persistence.UsernameEntity;
import com.veryplace.account.internal.persistence.UsernameRepository;
import com.veryplace.account.internal.shared.AccountDeletedException;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives every account one unique, public username.
 *
 * <p>After a change, the old username stays reserved for its owner. While it is reserved, the owner cannot choose
 * another new one. So one user can never hold more than two usernames.
 */
@Service
@RequiredArgsConstructor
class UsernameService {

    private static final Duration TIME_BETWEEN_CHANGES = Duration.ofDays(30);

    private final AccountRepository accounts;
    private final UsernameRepository usernames;
    private final SecurityHistory history;

    @Transactional(readOnly = true)
    public UsernameResponse show(UUID accountId) {
        AccountEntity account =
                accounts.findByIdAndDeletedAtIsNull(accountId).orElseThrow(AccountDeletedException::new);

        Optional<UsernameEntity> current = usernames.findCurrent(accountId);

        if (current.isEmpty()) {
            return new UsernameResponse(null, suggestFor(account.getName()), null, null);
        }

        Optional<UsernameEntity> old = usernames.findReserved(accountId, Instant.now());

        return new UsernameResponse(
                current.get().getUsername(),
                null,
                old.map(UsernameEntity::getUsername).orElse(null),
                old.map(UsernameEntity::getReservedUntil).orElse(null));
    }

    /** True when this user can have the username. An own username is always available. */
    @Transactional(readOnly = true)
    public boolean isAvailable(UUID accountId, String username) {
        return usernames.findTaken(List.of(username), Instant.now()).stream()
                .findFirst()
                .map(taken -> taken.belongsTo(accountId))
                .orElseGet(() -> !ReservedUsernames.contains(username));
    }

    /** Chooses the first username, or changes it. */
    @Transactional
    public void choose(UUID accountId, String username) {
        // Two tabs of one user must wait for each other. Otherwise both could change the username.
        accounts.findAndLockById(accountId)
                .filter(account -> !account.isDeleted())
                .orElseThrow(AccountDeletedException::new);

        Optional<UsernameEntity> current = usernames.findCurrent(accountId);

        if (current.isPresent() && current.get().getUsername().equals(username)) {
            return;
        }

        Instant now = Instant.now();
        Optional<UsernameEntity> old = usernames.findReserved(accountId, now);

        if (old.isPresent() && !old.get().getUsername().equals(username)) {
            throw new UsernameChangedRecentlyException();
        }

        if (!isAvailable(accountId, username)) {
            throw new UsernameTakenException();
        }

        usernames.deleteOld(accountId);
        current.ifPresent(replaced -> replaced.replace(TIME_BETWEEN_CHANGES));

        // Someone else can still be faster than us.
        if (usernames.take(username, accountId, now) == 0) {
            throw new UsernameTakenException();
        }

        if (current.isPresent()) {
            history.record(accountId, SecurityEventKind.USERNAME_CHANGED);
        }
    }

    /** Runs in every copy of the backend. An expired username is free already, so it does not matter when this runs. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void deleteExpired() {
        usernames.deleteExpired(Instant.now());
    }

    /** Empty only when all suggestions are taken, which should never happen. */
    private String suggestFor(String name) {
        List<String> suggestions = UsernameSuggestions.from(name);

        Set<String> taken = usernames.findTaken(suggestions, Instant.now()).stream()
                .map(UsernameEntity::getUsername)
                .collect(Collectors.toSet());

        return suggestions.stream()
                .filter(suggestion -> !taken.contains(suggestion))
                .findFirst()
                .orElse(null);
    }
}
