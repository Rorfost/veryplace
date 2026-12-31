package com.veryplace.files;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** The numbers of the files, for the module {@code admin}. */
public interface FileStatistics {

    /** All files together. */
    FileNumbers count();

    /** The uploads and downloads of one day in UTC. We know it only for the last 30 days. */
    long countTraffic(LocalDate day);

    UserFileNumbers countOf(UUID accountId);

    /** Leaves out users without files. */
    List<FileTotals> countTotals(Collection<UUID> accountIds);

    /** The users whose files take the most space, together with the trash. */
    List<UUID> findLargestUsers(int max);

    /** The files from this time that still exist, without the trash. */
    long countNew(Instant from, Instant to);
}
