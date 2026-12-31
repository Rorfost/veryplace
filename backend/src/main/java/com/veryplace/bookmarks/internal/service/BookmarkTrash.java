package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.trash.TableTrash;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/** The deleted bookmarks. Deletes them for good after their time in the trash. */
@Service
class BookmarkTrash extends TableTrash {

    private static final String OLD_BOOKMARKS = "delete-old-bookmarks";

    /** The title, or the address without the parts that nobody needs to read. */
    static final String NAME = "COALESCE(title, regexp_replace(url, '^https?://(www[.])?|/$', '', 'g'))";

    private static final int AT_ONCE = 1000;

    private final BookmarkRepository bookmarks;
    private final DueWork dueWork;

    BookmarkTrash(
            JdbcClient jdbc,
            ApplicationEventPublisher events,
            TransactionOperations transactions,
            BookmarkRepository bookmarks,
            DueWork dueWork) {

        super(jdbc, events, transactions, TrashKind.BOOKMARK, "bookmarks", NAME);
        this.bookmarks = bookmarks;
        this.dueWork = dueWork;
    }

    @BackgroundJob(OLD_BOOKMARKS)
    public void deleteOldBookmarks() {
        dueWork.run(
                OLD_BOOKMARKS,
                bookmarks.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE),
                this::deleteAfterItsTime);
    }
}
