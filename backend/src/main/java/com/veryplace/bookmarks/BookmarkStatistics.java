package com.veryplace.bookmarks;

import java.time.Instant;
import java.util.UUID;

/** The numbers of the bookmarks, for the module {@code admin}. Never an address or a title, because they are private. */
public interface BookmarkStatistics {

    /** The bookmarks of all users, without the trash. */
    long count();

    UserBookmarkNumbers countOf(UUID accountId);

    /** The bookmarks from this time that still exist, without the trash. */
    long countNew(Instant from, Instant to);
}
