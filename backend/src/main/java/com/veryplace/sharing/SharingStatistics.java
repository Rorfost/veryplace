package com.veryplace.sharing;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** The numbers of everything that people share, for the module {@code admin}. */
public interface SharingStatistics {

    /** @param since from when on something is new */
    SharingNumbers count(Instant since);

    long countNewItems(Instant from, Instant to);

    long countOpens(Instant from, Instant to);

    /** @param since from when on something is new */
    UserSharingNumbers countOf(UUID accountId, Instant since);

    /** Leaves out users who share nothing. */
    List<SharingTotals> countTotals(Collection<UUID> accountIds);

    /** The users whose items people opened most often since the start. */
    List<UUID> findMostOpenedUsers(int max);
}
