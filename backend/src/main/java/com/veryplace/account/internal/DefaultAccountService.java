package com.veryplace.account.internal;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.account.internal.persistence.AccountEntity;
import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.AccountSettingsEntity;
import com.veryplace.account.internal.persistence.AccountSettingsRepository;
import com.veryplace.account.internal.persistence.BannedUsernameRepository;
import com.veryplace.account.internal.persistence.UsernameEntity;
import com.veryplace.account.internal.persistence.UsernameRepository;
import com.veryplace.account.internal.photo.PhotoService;
import com.veryplace.account.internal.username.ReservedUsernames;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultAccountService implements AccountService {

    private final AccountRepository accounts;
    private final UsernameRepository usernames;
    private final BannedUsernameRepository banned;
    private final AccountSettingsRepository settings;

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findById(UUID id) {
        return accounts.findUsableById(id)
                .map(account ->
                        new Account(account.getId(), account.getEmail(), account.getName(), account.getCreatedAt()));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasConfirmedEmail(UUID accountId, String email) {
        return accounts.hasConfirmedEmail(accountId, email);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findIdByConfirmedEmail(String email) {
        return accounts.findByEmail(email)
                .map(AccountEntity::getId)
                .filter(id -> accounts.hasConfirmedEmail(id, email));
    }

    @Override
    @Transactional(readOnly = true)
    public ZoneId findTimeZone(UUID accountId) {
        return settings.findById(accountId)
                .map(AccountSettingsEntity::getTimeZone)
                .orElse(ZoneOffset.UTC);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findUsername(UUID accountId) {
        return usernames.findCurrent(accountId).map(UsernameEntity::getUsername);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Person> findPeople(Collection<UUID> accountIds) {
        Map<UUID, String> names = usernames.findAllCurrent(accountIds).stream()
                .collect(Collectors.toMap(UsernameEntity::getAccountId, UsernameEntity::getUsername));

        return accounts.findAllUsable(accountIds).stream()
                .collect(Collectors.toMap(
                        AccountEntity::getId,
                        account -> new Person(
                                account.getName(),
                                names.get(account.getId()),
                                PhotoService.addressOf(account.getPhotoId()))));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findIdByUsername(String username) {
        return usernames.findById(username).map(UsernameEntity::getAccountId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isUsernameFree(String username) {
        return !ReservedUsernames.contains(username) && !usernames.existsById(username) && !banned.existsById(username);
    }
}
