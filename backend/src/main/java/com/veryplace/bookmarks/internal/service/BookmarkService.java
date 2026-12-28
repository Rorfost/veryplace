package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkFilter;
import com.veryplace.bookmarks.internal.persistence.BookmarkFolderEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkFolderRepository;
import com.veryplace.bookmarks.internal.persistence.BookmarkList;
import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import com.veryplace.common.BrokenRule;
import com.veryplace.tags.UserTags;
import com.veryplace.trash.TrashTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookmarkService {

    /** With one more than a page has, we know if there is a next page. */
    private static final int ONE_MORE = BookmarkList.PAGE_SIZE + 1;

    private static final String UNIQUE_URL = "bookmarks_url_unique";

    private final BookmarkRepository bookmarks;
    private final BookmarkFolderRepository folders;
    private final BookmarkList list;
    private final UserTags tags;
    private final WebsiteLookup lookup;

    /** Who saves the same website again gets the bookmark that is there already. */
    @Transactional
    public SavedBookmark save(UUID accountId, NewBookmark newBookmark) {
        String url = BookmarkUrls.clean(newBookmark.url());

        // The bookmark is more important than its place. So it is saved, even when the folder is gone.
        UUID folderId = newBookmark.folderId() == null
                ? null
                : findAndLockFolder(accountId, newBookmark.folderId()).orElse(null);
        Set<UUID> tagIds = tags.findAndLock(accountId, newBookmark.tagIds());

        boolean isNew = bookmarks.insert(accountId, url, newBookmark.title(), newBookmark.description(), folderId) == 1;
        BookmarkEntity bookmark =
                bookmarks.findByAccountIdAndUrl(accountId, url).orElseThrow(BookmarkNotFoundException::new);

        if (isNew) {
            bookmark.changeTags(tagIds);
        }

        if (isNew && bookmark.getTitle() == null) {
            lookup.startAfterSaving(bookmark);
        }

        return new SavedBookmark(bookmark, isNew);
    }

    /** @param cursor the last bookmark of the page before. Empty for the first page */
    @Transactional(readOnly = true)
    public BookmarkPage findPage(UUID accountId, BookmarkFilter filter, UUID cursor) {
        List<BookmarkEntity> found = list.find(accountId, filter, cursor, ONE_MORE);
        List<BookmarkEntity> page = found.stream().limit(BookmarkList.PAGE_SIZE).toList();
        UUID nextCursor = found.size() == ONE_MORE ? page.getLast().getId() : null;

        return new BookmarkPage(page, nextCursor);
    }

    @Transactional(readOnly = true)
    public BookmarkEntity find(UUID accountId, UUID bookmarkId) {
        return bookmarks.findByIdAndAccountId(bookmarkId, accountId).orElseThrow(BookmarkNotFoundException::new);
    }

    @Transactional
    public BookmarkEntity update(UUID accountId, UUID bookmarkId, BookmarkChanges changes) {
        // The folder and the tags come before the bookmark, like when somebody deletes one of them.
        // The other way round, two changes could wait for each other forever.
        Optional<UUID> folderId = changes.folderId() == null
                ? null
                : changes.folderId()
                        .map(id -> findAndLockFolder(accountId, id).orElseThrow(BookmarkFolderNotFoundException::new));
        Set<UUID> tagIds = changes.tagIds() == null ? null : tags.findAndLock(accountId, changes.tagIds());

        BookmarkEntity bookmark = findAndLock(accountId, bookmarkId);

        if (changes.url() != null) {
            bookmark.changeUrl(BookmarkUrls.clean(changes.url()));
        }

        if (changes.title() != null) {
            bookmark.rename(changes.title().orElse(null));
        }

        if (changes.description() != null) {
            bookmark.describe(changes.description().orElse(null));
        }

        if (folderId != null) {
            bookmark.moveTo(folderId.orElse(null));
        }

        if (tagIds != null) {
            bookmark.changeTags(tagIds);
        }

        if (bookmark.getTitle() == null && (changes.url() != null || changes.title() != null)) {
            lookup.startAfterSaving(bookmark);
        }

        refuseTheSameWebsiteTwice(bookmarks::flush);

        return bookmark;
    }

    @Transactional
    public void moveToTrash(UUID accountId, UUID bookmarkId) {
        findAndLock(accountId, bookmarkId).moveToTrash();
    }

    /** A bookmark that is not in the trash stays as it is, so the browser can safely ask two times. */
    @Transactional
    public BookmarkEntity restore(UUID accountId, UUID bookmarkId) {
        refuseTheSameWebsiteTwice(() -> bookmarks.takeOutOfTrash(bookmarkId, accountId, TrashTime.oldestDeletion()));

        return find(accountId, bookmarkId);
    }

    private Optional<UUID> findAndLockFolder(UUID accountId, UUID folderId) {
        return folders.findAndLockByIdAndAccountId(folderId, accountId).map(BookmarkFolderEntity::getId);
    }

    private static void refuseTheSameWebsiteTwice(Runnable change) {
        try {
            change.run();
        } catch (DataIntegrityViolationException exception) {
            throw BrokenRule.is(UNIQUE_URL, exception) ? new BookmarkExistsException() : exception;
        }
    }

    /** Two changes at the same moment must wait for each other. Otherwise a change could undo the deletion. */
    private BookmarkEntity findAndLock(UUID accountId, UUID bookmarkId) {
        return bookmarks.findAndLockByIdAndAccountId(bookmarkId, accountId).orElseThrow(BookmarkNotFoundException::new);
    }
}
