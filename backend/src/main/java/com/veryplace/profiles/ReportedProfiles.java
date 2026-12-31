package com.veryplace.profiles;

import com.veryplace.sharing.BlockReason;
import java.util.Optional;
import java.util.UUID;

/** Finds and stops the profiles that visitors report, for the module {@code feedback}. */
public interface ReportedProfiles {

    /**
     * @param username the current one or an old one
     * @param visitorAddress the network address, to stop someone who collects usernames
     * @throws ProfileNotFoundException when visitors cannot see it now
     */
    ReportedProfile find(String username, String visitorAddress);

    /** How it is now. Empty when the account is gone. */
    Optional<ReportedProfile> find(UUID accountId);

    /** Nobody sees the profile anymore. Its owner can still change it, but not turn it on. */
    void block(UUID accountId, BlockReason reason);

    void unblock(UUID accountId);
}
