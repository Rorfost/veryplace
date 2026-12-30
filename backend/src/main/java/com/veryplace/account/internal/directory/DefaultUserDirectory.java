package com.veryplace.account.internal.directory;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.account.SecurityEventsResponse;
import com.veryplace.account.User;
import com.veryplace.account.UserDetails;
import com.veryplace.account.UserDirectory;
import com.veryplace.account.UserPage;
import com.veryplace.account.UserStatus;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.SecurityEventRepository;
import com.veryplace.account.internal.persistence.UsernameEntity;
import com.veryplace.account.internal.persistence.UsernameRepository;
import com.veryplace.account.internal.securityhistory.SecurityHistoryService;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultUserDirectory implements UserDirectory {

    private static final int PAGE_SIZE = 20;

    /** Later than every ID that we give, because our IDs start with the time. */
    private static final UUID NO_CURSOR = new UUID(-1, -1);

    private final AccountRepository accounts;
    private final UsernameRepository usernames;
    private final SecurityEventRepository events;
    private final SecurityHistoryService history;

    @Override
    @Transactional(readOnly = true)
    public UserPage findPage(UserStatus status, String search, UUID cursor) {
        // People also write a username as "@raj".
        String word = search.strip().toLowerCase(Locale.ROOT).replaceFirst("^@", "");
        Optional<UUID> accountId = readId(word);

        if (accountId.isPresent()) {
            return new UserPage(findAll(List.of(accountId.get())), null);
        }

        // One more than we show, so we know if there is another page.
        List<AccountEntity> found = accounts.search(
                status == null ? "" : status.name(),
                word,
                cursor == null ? NO_CURSOR : cursor,
                Limit.of(PAGE_SIZE + 1));

        List<User> page = describeAll(found.stream().limit(PAGE_SIZE).toList());
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new UserPage(page, nextCursor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAll(List<UUID> accountIds) {
        Map<UUID, User> found =
                describeAll(accounts.findAllById(accountIds)).stream().collect(toMap(User::id, identity()));

        return accountIds.stream().map(found::get).filter(Objects::nonNull).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails find(UUID accountId) {
        AccountEntity account = accounts.findById(accountId).orElseThrow(UserNotFoundException::new);

        return new UserDetails(
                describeAll(List.of(account)).getFirst(),
                usernames.findOld(accountId).stream()
                        .map(UsernameEntity::getUsername)
                        .toList(),
                account.getEmailVerifiedAt() != null,
                account.getPasswordHash() != null,
                account.getGoogleId() != null,
                account.getPhotoId() != null,
                events.findLastLogin(accountId).orElse(null),
                account.getDeletedAt(),
                account.isDeleted() ? account.getRestorableUntil() : null,
                account.getBlockedAt(),
                account.getBlockReason());
    }

    @Override
    @Transactional(readOnly = true)
    public SecurityEventsResponse findSecurityEvents(UUID accountId, UUID cursor) {
        if (!accounts.existsById(accountId)) {
            throw new UserNotFoundException();
        }

        return history.findPage(accountId, cursor);
    }

    private static Optional<UUID> readId(String text) {
        try {
            return Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    /** Asks for the usernames of all accounts only one time. */
    private List<User> describeAll(Collection<AccountEntity> found) {
        List<UUID> accountIds = found.stream().map(AccountEntity::getId).toList();

        Map<UUID, String> current = usernames.findAllCurrent(accountIds).stream()
                .collect(toMap(UsernameEntity::getAccountId, UsernameEntity::getUsername));

        return found.stream()
                .map(account -> new User(
                        account.getId(),
                        current.get(account.getId()),
                        account.getName(),
                        account.getEmail(),
                        account.getStatus(),
                        account.getCreatedAt()))
                .toList();
    }
}
