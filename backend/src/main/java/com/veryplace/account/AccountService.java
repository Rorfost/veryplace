package com.veryplace.account;

import java.util.Optional;
import java.util.UUID;

/** What other modules may ask about accounts. Sign up and login stay inside this module. */
public interface AccountService {

    /** Empty when no account has this ID, or when its owner deleted it. */
    Optional<Account> findById(UUID id);
}
