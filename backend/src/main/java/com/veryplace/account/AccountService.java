package com.veryplace.account;

import java.time.ZoneId;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** What other modules may ask about accounts. Sign up and login stay inside this module. */
public interface AccountService {

    /** Empty when no account has this ID, and when it is deleted or blocked. */
    Optional<Account> findById(UUID id);

    /**
     * True when this account works and its confirmed email address is this one.
     *
     * @param email in any letter case
     */
    boolean hasConfirmedEmail(UUID accountId, String email);

    /**
     * Never tell a user what this finds. Nobody may learn which email has an account here.
     *
     * @param email in any letter case
     */
    Optional<UUID> findIdByConfirmedEmail(String email);

    /** The time zone of the user. UTC as long as we do not know it. */
    ZoneId findTimeZone(UUID accountId);

    /** The current username. Empty until the user chooses one. */
    Optional<String> findUsername(UUID accountId);

    /** Leaves out deleted and blocked accounts, so decide also what to show for somebody who is missing. */
    Map<UUID, Person> findPeople(Collection<UUID> accountIds);

    /**
     * Whose username this is, or was. Also finds a deleted or blocked account, so ask {@link #findById} before you show something.
     *
     * @param username in small letters
     */
    Optional<UUID> findIdByUsername(String username);

    /**
     * False when somebody has or had this username, or when nobody can take it, such as "admin" or one that we banned.
     *
     * @param username in small letters. It can also have "-", which no real username has
     */
    boolean isUsernameFree(String username);
}
