package com.veryplace.profiles;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Who has a public profile, for the module {@code admin}. It never says what is on a private one. */
public interface ProfileDirectory {

    /** Every user is in the answer, also the ones who never opened the page for their profile. */
    Map<UUID, ProfileState> findAll(Collection<UUID> accountIds);
}
