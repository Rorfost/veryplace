package com.veryplace.account;

import java.util.List;
import java.util.UUID;

/**
 * Finds users for the admin, also deleted and blocked ones. Only the module {@code admin} may use it, and
 * {@code feedback} for what it shows to the admin.
 */
public interface UserDirectory {

    /**
     * 20 users at a time. The newest is first.
     *
     * @param status {@code null} for all
     * @param search the ID of an account, or a part of its email, its name or one of its usernames. Empty for all
     * @param cursor the last user of the page before, or {@code null} for the first page
     */
    UserPage findPage(UserStatus status, String search, UUID cursor);

    /** In the same order. Leaves out accounts that do not exist anymore. */
    List<User> findAll(List<UUID> accountIds);

    /** @throws com.veryplace.account.errors.UserNotFoundException when no account has this ID */
    UserDetails find(UUID accountId);

    /**
     * What happened with the security of the account, 20 entries at a time. The newest is first.
     *
     * @param cursor the last entry of the page before, or {@code null} for the first page
     */
    SecurityEventsResponse findSecurityEvents(UUID accountId, UUID cursor);
}
