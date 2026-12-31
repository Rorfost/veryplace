package com.veryplace.bookmarks.internal.web;

import com.veryplace.access.AccessService;
import com.veryplace.access.RightTooLowException;
import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkFilter;
import com.veryplace.bookmarks.internal.service.BookmarkAddressTooLongException;
import com.veryplace.bookmarks.internal.service.BookmarkExistsException;
import com.veryplace.bookmarks.internal.service.BookmarkLimits;
import com.veryplace.bookmarks.internal.service.BookmarkNotFoundException;
import com.veryplace.bookmarks.internal.service.BookmarkPage;
import com.veryplace.bookmarks.internal.service.BookmarkService;
import com.veryplace.bookmarks.internal.service.InvalidBookmarkAddressException;
import com.veryplace.bookmarks.internal.service.SavedBookmark;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionName;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.ThingsInCollections;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookmarks")
@RequiredArgsConstructor
class BookmarkController {

    private final BookmarkService bookmarks;
    private final BookmarkLimits limits;
    private final ThingsInCollections collections;
    private final AccessService access;

    @Operation(
            summary = "Save a website as a bookmark",
            description =
                    "Only the address is required. Without a title, we open the website in the background and use its title and"
                            + " description. A user has each website only once: for the same address again, the answer has the"
                            + " bookmark that is there already. A bookmark is private: only its owner can read it. With a"
                            + " collection, the bookmark goes into it at once and belongs to its owner.")
    @ApiErrors({
        CollectionNotFoundException.class,
        CollectionFullException.class,
        RightTooLowException.class,
        InvalidBookmarkAddressException.class,
        BookmarkAddressTooLongException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    SavedBookmarkResponse saveBookmark(
            @AuthenticationPrincipal UUID accountId,
            @RequestParam(required = false) UUID collectionId,
            @Valid @RequestBody SaveBookmarkRequest request) {
        limits.checkNew(accountId);

        SavedBookmark saved = bookmarks.save(accountId, request.toNewBookmark(), collectionId);

        return new SavedBookmarkResponse(describe(accountId, saved.bookmark()), saved.isNew());
    }

    @Operation(
            summary = "Show my bookmarks",
            description = "The newest ones come first. Bookmarks in the trash are not in the list.")
    @GetMapping
    BookmarksResponse showMyBookmarks(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "Only the bookmarks in this collection.") @RequestParam(required = false)
                    UUID collectionId,
            @Parameter(description = "Only the bookmarks with this tag.") @RequestParam(required = false) UUID tagId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        BookmarkPage page = bookmarks.findPage(accountId, new BookmarkFilter(collectionId, tagId), cursor);

        return BookmarksResponse.from(page, findCollections(accountId, page.bookmarks()));
    }

    @Operation(summary = "Show a bookmark", description = "Mine, or one in a collection that somebody shared with me.")
    @ApiErrors(BookmarkNotFoundException.class)
    @GetMapping("/{bookmarkId}")
    BookmarkResponse showBookmark(@AuthenticationPrincipal UUID accountId, @PathVariable UUID bookmarkId) {
        return describe(accountId, bookmarks.find(accountId, bookmarkId));
    }

    @Operation(
            summary = "Change a bookmark",
            description =
                    "A field that the request does not have stays the same. When the title is empty after a change of the"
                            + " address or the title, we ask the website for it. Somebody with the right to edit can change"
                            + " the title and the description.")
    @ApiErrors({
        BookmarkNotFoundException.class,
        RightTooLowException.class,
        InvalidBookmarkAddressException.class,
        BookmarkAddressTooLongException.class,
        BookmarkExistsException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/{bookmarkId}")
    BookmarkResponse updateBookmark(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID bookmarkId,
            @Valid @RequestBody UpdateBookmarkRequest request) {
        limits.checkChange(accountId);

        return describe(accountId, bookmarks.update(accountId, bookmarkId, request.toChanges()));
    }

    @Operation(
            summary = "Delete a bookmark",
            description = "The bookmark goes to the trash. The owner can restore it for 30 days.")
    @ApiErrors(BookmarkNotFoundException.class)
    @DeleteMapping("/{bookmarkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBookmark(@AuthenticationPrincipal UUID accountId, @PathVariable UUID bookmarkId) {
        bookmarks.moveToTrash(accountId, bookmarkId);
    }

    @Operation(
            summary = "Restore a deleted bookmark",
            description =
                    "Works for 30 days after the bookmark was deleted. A bookmark that is not in the trash stays the same."
                            + " It fails when the user saved the same website again in the meantime.")
    @ApiErrors({BookmarkNotFoundException.class, BookmarkExistsException.class, TooManyRequestsException.class})
    @PostMapping("/{bookmarkId}/restore")
    BookmarkResponse restoreBookmark(@AuthenticationPrincipal UUID accountId, @PathVariable UUID bookmarkId) {
        limits.checkChange(accountId);

        return describe(accountId, bookmarks.restore(accountId, bookmarkId));
    }

    private BookmarkResponse describe(UUID accountId, BookmarkEntity bookmark) {
        return accountId.equals(bookmark.getAccountId())
                ? BookmarkResponse.from(bookmark, findCollections(accountId, List.of(bookmark)))
                : BookmarkResponse.from(bookmark, access.describe(accountId, bookmark));
    }

    private Map<UUID, List<CollectionName>> findCollections(UUID accountId, List<BookmarkEntity> page) {
        return collections.findCollections(
                accountId,
                ThingKind.BOOKMARK,
                page.stream().map(BookmarkEntity::getId).toList());
    }
}
