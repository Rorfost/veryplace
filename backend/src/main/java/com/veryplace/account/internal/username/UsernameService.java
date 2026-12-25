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
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives every account one unique, public username.
 *
 * <p>An old username stays with its owner forever, because it can be in links that people still have. In the first days
 * after a change, the owner can only go back to the last one. So nobody can collect many good names.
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

        Optional<UsernameEntity> last = findChangedRecently(accountId, Instant.now());

        return new UsernameResponse(
                current.get().getUsername(),
                null,
                last.map(UsernameEntity::getUsername).orElse(null),
                last.map(old -> old.getReplacedAt().plus(TIME_BETWEEN_CHANGES)).orElse(null));
    }

    /** True when this user can have the username. An own username is always available, also an old one. */
    @Transactional(readOnly = true)
    public boolean isAvailable(UUID accountId, String username) {
        return usernames
                .findById(username)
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
        Optional<UsernameEntity> last = findChangedRecently(accountId, now);

        if (last.isPresent() && !last.get().getUsername().equals(username)) {
            throw new UsernameChangedRecentlyException();
        }

        if (!isAvailable(accountId, username)) {
            throw new UsernameTakenException();
        }

        current.ifPresent(old -> old.replace(now));

        // Someone else can still be faster than us.
        if (usernames.take(username, accountId) == 0) {
            throw new UsernameTakenException();
        }

        if (current.isPresent()) {
            history.record(accountId, SecurityEventKind.USERNAME_CHANGED);
        }
    }

    /** The last old username, while the user cannot choose a new one. */
    private Optional<UsernameEntity> findChangedRecently(UUID accountId, Instant now) {
        return usernames.findReplacedAfter(accountId, now.minus(TIME_BETWEEN_CHANGES));
    }

    /** Empty only when all suggestions are taken, which should never happen. */
    private String suggestFor(String name) {
        List<String> suggestions = UsernameSuggestions.from(name);

        Set<String> taken = usernames.findAllById(suggestions).stream()
                .map(UsernameEntity::getUsername)
                .collect(Collectors.toSet());

        return suggestions.stream()
                .filter(suggestion -> !taken.contains(suggestion))
                .findFirst()
                .orElse(null);
    }
}
