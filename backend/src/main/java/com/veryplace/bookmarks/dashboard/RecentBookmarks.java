package com.veryplace.bookmarks.dashboard;

import java.util.List;
import java.util.UUID;

/** What a user saved last. */
public interface RecentBookmarks {

    /** The newest one first. Never a bookmark in the trash. */
    List<RecentBookmark> find(UUID accountId, int max);
}
