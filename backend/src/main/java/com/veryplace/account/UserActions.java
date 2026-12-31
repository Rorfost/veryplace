package com.veryplace.account;

import java.util.UUID;

/**
 * What the admin can do with the account of somebody else, for the module {@code admin}. No other module may use it.
 *
 * <p>Every method throws a {@link com.veryplace.account.errors.UserNotFoundException} when there is no such account, and
 * a {@link com.veryplace.account.errors.UserChangedException} when the action does not fit to the account anymore. The
 * user sees each change in the security history, and gets an email about the important ones.
 */
public interface UserActions {

    void logOutDevice(UUID accountId, UUID sessionId);

    void logOutEverywhere(UUID accountId);

    /** Sends the same email as "Forgot password?". The admin never sees the link. */
    void sendPasswordReset(UUID accountId);

    /** Sends the email to confirm the address again. Only its owner can confirm it, and never the admin. */
    void sendConfirmation(UUID accountId);

    /** Logs the user out everywhere and stops everything that the user shares, until {@link #unblock}. */
    void block(UUID accountId, AccountBlockReason reason);

    void unblock(UUID accountId);

    /**
     * Takes a username away, and nobody can choose it again. Links with it stop. When it was the current one, the user
     * must choose another one at the next visit.
     *
     * @param username the current one, or an old one that still belongs to the user
     */
    void banUsername(UUID accountId, String username);

    /** Takes the profile photo away everywhere. The user can choose another one. */
    void removePhoto(UUID accountId);

    /** The same as when users delete their account: it can come back for 30 days. */
    void delete(UUID accountId);

    void restore(UUID accountId);

    /** Removes a deleted account with everything in it, at once. Nobody can undo it. */
    void deleteForGood(UUID accountId);
}
