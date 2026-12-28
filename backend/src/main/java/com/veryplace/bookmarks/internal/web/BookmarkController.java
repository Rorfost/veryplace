package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.persistence.BookmarkFilter;
import com.veryplace.bookmarks.internal.service.BookmarkAddressTooLongException;
import com.veryplace.bookmarks.internal.service.BookmarkExistsException;
import com.veryplace.bookmarks.internal.service.BookmarkFolderNotFoundException;
import com.veryplace.bookmarks.internal.service.BookmarkLimits;
import com.veryplace.bookmarks.internal.service.BookmarkNotFoundException;
import com.veryplace.bookmarks.internal.service.BookmarkService;
import com.veryplace.bookmarks.internal.service.InvalidBookmarkAddressException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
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

    @Operation(
            summary = "Save a website as a bookmark",
            description =
                    "Only the address is required. Without a title, we open the website in the background and use its title and"
                            + " description. A user has each website only once: for the same address again, the answer has the"
                            + " bookmark that is there already. A bookmark is private: only its owner can read it.")
    @ApiErrors({
        InvalidBookmarkAddressException.class,
        BookmarkAddressTooLongException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    SavedBookmarkResponse saveBookmark(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody SaveBookmarkRequest request) {
        limits.checkNew(accountId);

        return SavedBookmarkResponse.from(bookmarks.save(accountId, request.toNewBookmark()));
    }

    @Operation(
            summary = "Show my bookmarks",
            description = "The newest ones come first. Bookmarks in the trash are not in the list.")
    @GetMapping
    BookmarksResponse showMyBookmarks(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "Only the bookmarks in this folder.") @RequestParam(required = false)
                    UUID folderId,
            @Parameter(description = "Only the bookmarks with this tag.") @RequestParam(required = false) UUID tagId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return BookmarksResponse.from(bookmarks.findPage(accountId, new BookmarkFilter(folderId, tagId), cursor));
    }

    @Operation(summary = "Show one of my bookmarks")
    @ApiErrors(BookmarkNotFoundException.class)
    @GetMapping("/{bookmarkId}")
    BookmarkResponse showBookmark(@AuthenticationPrincipal UUID accountId, @PathVariable UUID bookmarkId) {
        return BookmarkResponse.from(bookmarks.find(accountId, bookmarkId));
    }

    @Operation(
            summary = "Change a bookmark",
            description =
                    "A field that the request does not have stays the same. When the title is empty after a change of the"
                            + " address or the title, we ask the website for it.")
    @ApiErrors({
        BookmarkNotFoundException.class,
        BookmarkFolderNotFoundException.class,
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

        return BookmarkResponse.from(bookmarks.update(accountId, bookmarkId, request.toChanges()));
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

        return BookmarkResponse.from(bookmarks.restore(accountId, bookmarkId));
    }
}
