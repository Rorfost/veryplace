package com.veryplace.account;

import java.util.UUID;

/**
 * Deletes everything of one user in one module, when the account is removed for good. Every module with data of a user
 * needs one, and most of them can extend {@link TableRemover}.
 *
 * <p>All of them run in one transaction, together with the account itself. So either everything is gone or nothing.
 */
public interface AccountDataRemover {

    /**
     * In the place of a person who did something for others, such as a text in a note of somebody else. No account has this
     * ID.
     */
    UUID SOMEBODY_WHO_LEFT = new UUID(0, 0);

    /** Only for the database. When something outside must go too, such as a file, leave a job what it needs for it. */
    void removeAll(UUID accountId);
}
