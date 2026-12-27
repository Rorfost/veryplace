package com.veryplace.account;

import java.time.Instant;

/** The numbers of all accounts together, for the module {@code admin}. */
public interface AccountStatistics {

    /** @param since from when on a user is new */
    AccountNumbers count(Instant since);

    /** Everybody who confirmed a new account in this time, also when the account is gone by now. */
    long countNew(Instant from, Instant to);
}
