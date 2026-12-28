package com.veryplace.account;

import java.io.InputStream;
import java.util.UUID;

/** What the module {@code export} needs from an account. No other module may use it. */
public interface AccountExport {

    /**
     * Refuses a wrong password, or a wrong username when the account has no password. This is slow, so do not call it
     * inside a transaction.
     */
    void confirmOwner(UUID accountId, ConfirmOwnerRequest request);

    /** Adds an entry to the security history, so the owner notices when it was somebody else. */
    void recordExport(UUID accountId);

    ExportedAccount find(UUID accountId);

    /** @param cursor the last entry of the page before. Empty for the first page */
    SecurityEventsResponse findSecurityEvents(UUID accountId, UUID cursor);

    boolean hasPhoto(UUID accountId);

    /** The profile photo, as JPEG. Always close it, and do not call this inside a transaction. */
    InputStream openPhoto(UUID accountId);
}
