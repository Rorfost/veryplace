package com.veryplace.account;

import java.time.Instant;
import java.util.List;

/** Usernames that nobody can choose, for the module {@code admin}. */
public interface BannedUsernames {

    /** The newest is first, at most 500. */
    List<BannedUsername> findAll();

    /** @throws com.veryplace.account.errors.UsernameInUseException when it belongs to somebody, also as an old one */
    void ban(String username);

    /** From now on, everybody can choose it again. */
    void allow(String username);

    record BannedUsername(String username, Instant bannedAt) {}
}
