package com.veryplace.bookmarks.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkFilter;
import com.veryplace.bookmarks.internal.persistence.BookmarkList;
import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import com.veryplace.collections.NewThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.common.BrokenRule;
import com.veryplace.tags.UserTags;
import com.veryplace.trash.TrashTime;
import java.util.List;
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
    private final BookmarkList list;
    private final UserTags tags;
    private final WebsiteLookup lookup;
    private final AccessService access;
    private final NewThings newThings;

    /**
     * Who saves the same website again gets the bookmark that is there already. In a collection of somebody else, the
     * bookmark belongs to the owner and is always a new one, so nobody finds out what the owner saved before.
     *
     * @param collectionId a collection that gets it at once. {@code null} for none
     */
    @Transactional
    public SavedBookmark save(UUID accountId, NewBookmark newBookmark, UUID collectionId) {
        String url = BookmarkUrls.clean(newBookmark.url());
        UUID ownerId = newThings.findOwner(accountId, collectionId);
        SavedBookmark saved = accountId.equals(ownerId)
                ? saveOwn(accountId, url, newBookmark)
                : new SavedBookmark(
                        bookmarks.save(
                                BookmarkEntity.fromOther(ownerId, url, newBookmark.title(), newBookmark.description())),
                        true);

        if (saved.isNew() && saved.bookmark().getTitle() == null) {
            lookup.startAfterSaving(saved.bookmark());
        }

        newThings.add(
                accountId, collectionId, ThingKind.BOOKMARK, saved.bookmark().getId());

        return saved;
    }

    private SavedBookmark saveOwn(UUID accountId, String url, NewBookmark newBookmark) {

        Set<UUID> tagIds = tags.findAndLock(accountId, newBookmark.tagIds());

        boolean isNew = bookmarks.insert(accountId, url, newBookmark.title(), newBookmark.description()) == 1;
        BookmarkEntity bookmark = bookmarks.findOwn(accountId, url).orElseThrow(BookmarkNotFoundException::new);

        if (isNew) {
            bookmark.changeTags(tagIds);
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
        return access.open(accountId, bookmarks.findOfAnybody(bookmarkId), Right.VIEW)
                .orElseThrow(BookmarkNotFoundException::new);
    }

    /**
     * The address is only for the owner. Otherwise an editor could send other people to a dangerous website, and could find
     * out which websites the owner saved outside of the collection. The tags are only for the owner too.
     */
    private static Right rightFor(BookmarkChanges changes) {
        return changes.url() == null && changes.tagIds() == null ? Right.EDIT : Right.OWNER;
    }

    @Transactional
    public BookmarkEntity update(UUID accountId, UUID bookmarkId, BookmarkChanges changes) {
        // The tags come before the bookmark, like when somebody deletes one of them.
        // The other way round, two changes could wait for each other forever.
        Set<UUID> tagIds = changes.tagIds() == null ? null : tags.findAndLock(accountId, changes.tagIds());

        BookmarkEntity bookmark = access.open(accountId, bookmarks.findAndLockOfAnybody(bookmarkId), rightFor(changes))
                .orElseThrow(BookmarkNotFoundException::new);

        if (changes.url() != null) {
            bookmark.changeUrl(BookmarkUrls.clean(changes.url()));
        }

        if (changes.title() != null) {
            bookmark.rename(changes.title().orElse(null));
        }

        if (changes.description() != null) {
            bookmark.describe(changes.description().orElse(null));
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

        return findAndLock(accountId, bookmarkId);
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
