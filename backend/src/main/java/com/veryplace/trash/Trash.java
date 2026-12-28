package com.veryplace.trash;

import java.util.List;
import java.util.UUID;

/** The deleted items of one kind. Items whose time is over do not count, also when their row still exists. */
public interface Trash {

    TrashKind kind();

    /**
     * The items of one user, the last deleted one first. For the same moment, the ID decides.
     *
     * @param after the last item of the page before. {@code null} for the first page
     */
    List<TrashedItem> find(UUID accountId, TrashPosition after, int max);

    /** @return false when this user has no such item in the trash */
    boolean deleteForever(UUID accountId, UUID itemId);

    void empty(UUID accountId);
}
