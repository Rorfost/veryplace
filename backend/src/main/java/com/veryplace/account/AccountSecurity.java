package com.veryplace.account;

import java.util.UUID;

/** What the module {@code admin} needs from the login of an account. No other module may use it. */
public interface AccountSecurity {

    /**
     * Counts one try, together with all other places that ask for the current password. This is slow, so do not call it
     * inside a transaction.
     *
     * @return false for a wrong password, and for an account without one
     */
    boolean isCurrentPassword(UUID accountId, String password);

    /** Adds an entry to the security history, so the admin notices when it was somebody else. */
    void recordAdminAreaOpened(UUID accountId);
}
