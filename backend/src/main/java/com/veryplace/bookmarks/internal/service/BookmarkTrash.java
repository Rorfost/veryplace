package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Deletes bookmarks for good after their time in the trash. */
@Service
@RequiredArgsConstructor
class BookmarkTrash {

    private static final String OLD_BOOKMARKS = "delete-old-bookmarks";

    /** For this time, the owner can take a bookmark out of the trash. */
    private static final Duration TIME_IN_THE_TRASH = Duration.ofDays(30);

    private static final int AT_ONCE = 1000;

    private final BookmarkRepository bookmarks;
    private final DueWork dueWork;

    @BackgroundJob(OLD_BOOKMARKS)
    public void deleteOldBookmarks() {
        dueWork.run(
                OLD_BOOKMARKS,
                bookmarks.findOldInTheTrash(endOfTheTrash(), AT_ONCE),
                bookmarkId -> bookmarks.deleteOldInTheTrash(bookmarkId, endOfTheTrash()));
    }

    /** A bookmark that went into the trash before this time is gone for its owner. */
    static Instant endOfTheTrash() {
        return Instant.now().minus(TIME_IN_THE_TRASH);
    }
}
