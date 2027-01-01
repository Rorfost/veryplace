package com.veryplace.profiles;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The users who everybody may see, because their profile is public. */
public interface PublicPeople {

    /** Leaves out everybody whose profile is off or stopped, and whose account does not work. */
    Map<UUID, PublicPerson> findAll(Collection<UUID> accountIds);

    /** The same for one username. Only for a search, because it does not count wrong guesses. */
    Optional<UUID> findByUsername(String username);

    /**
     * For an address with a username in it.
     *
     * @param visitorAddress the network address, to stop someone who collects usernames
     * @throws ProfileNotFoundException when {@link #findAll} leaves this person out
     */
    UUID findAccount(String username, String visitorAddress);
}
