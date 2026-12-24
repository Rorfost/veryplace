package com.veryplace.account.internal.profile;

import com.veryplace.account.internal.persistence.AccountRepository;
import com.veryplace.account.internal.persistence.UsernameEntity;
import com.veryplace.account.internal.persistence.UsernameRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Shows and changes the account of the user who is logged in. */
@Service
@RequiredArgsConstructor
class ProfileService {

    private final AccountRepository accounts;
    private final UsernameRepository usernames;

    /** Empty until the user chooses one. */
    @Transactional(readOnly = true)
    public Optional<String> findUsername(UUID accountId) {
        return usernames.findCurrent(accountId).map(UsernameEntity::getUsername);
    }

    /** Changes nothing when the account was deleted. */
    @Transactional
    public void rename(UUID accountId, String name) {
        accounts.findByIdAndDeletedAtIsNull(accountId).ifPresent(account -> account.rename(name));
    }
}
