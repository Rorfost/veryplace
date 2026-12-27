package com.veryplace.files;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** The numbers of the files, for the module {@code admin}. */
public interface FileStatistics {

    /** All files together. */
    FileNumbers count();

    UserFileNumbers countOf(UUID accountId);

    /** Leaves out users without files. */
    List<FileTotals> countTotals(Collection<UUID> accountIds);

    /** The users whose files take the most space, together with the trash. */
    List<UUID> findLargestUsers(int max);
}
