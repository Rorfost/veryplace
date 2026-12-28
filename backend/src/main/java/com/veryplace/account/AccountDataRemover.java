package com.veryplace.account;

import java.util.UUID;

/**
 * Deletes everything of one user in one module, when the account is removed for good. Every module with data of a user
 * needs one, and most of them can extend {@link TableRemover}.
 *
 * <p>All of them run in one transaction, together with the account itself. So either everything is gone or nothing.
 */
public interface AccountDataRemover {

    /** Only for the database. When something outside must go too, such as a file, leave a job what it needs for it. */
    void removeAll(UUID accountId);
}
