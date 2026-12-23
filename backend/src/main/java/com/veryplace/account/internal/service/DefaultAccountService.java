package com.veryplace.account.internal.service;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.account.internal.persistence.AccountRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class DefaultAccountService implements AccountService {

    private final AccountRepository accounts;

    DefaultAccountService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findById(UUID id) {
        return accounts.findByIdAndDeletedAtIsNull(id)
                .map(account -> new Account(account.getId(), account.getEmail(), account.getName()));
    }
}
