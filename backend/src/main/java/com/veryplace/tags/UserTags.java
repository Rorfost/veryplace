package com.veryplace.tags;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/** For every module with items that can have tags. */
public interface UserTags {

    /**
     * Call it in the transaction that gives the tags to an item, before you lock the item. Nobody can delete these tags
     * until the transaction ends.
     *
     * @return the tags that exist and belong to this user. The others are left out
     */
    Set<UUID> findAndLock(UUID accountId, Collection<UUID> tagIds);

    /** For the export of a user. */
    TagNames findNames(UUID accountId);
}
