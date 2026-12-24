package com.veryplace.account.internal.profile;

import com.veryplace.account.internal.persistence.AccountRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Changes the account of the user who is logged in. */
@Service
@RequiredArgsConstructor
class ProfileService {

    private final AccountRepository accounts;

    /** Changes nothing when the account was deleted. */
    @Transactional
    public void rename(UUID accountId, String name) {
        accounts.findByIdAndDeletedAtIsNull(accountId).ifPresent(account -> account.rename(name));
    }
}
