package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkImport;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookmarks/import")
@RequiredArgsConstructor
class BookmarkImportController {

    private final BookmarkImport bookmarks;

    @Operation(
            summary = "Import bookmarks",
            description =
                    "For the bookmarks of a browser, at most 200 at once. The website reads the file, so we never get the file"
                            + " itself. We do not open the websites. The answer has the ID of each bookmark in the same"
                            + " order, also for one that the user had already. It has nothing for an address that is not a"
                            + " website. To put them into a collection, add them after that.")
    @ApiErrors(TooManyRequestsException.class)
    @PostMapping
    ImportedBookmarksResponse importBookmarks(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody ImportBookmarksRequest request) {

        return new ImportedBookmarksResponse(bookmarks.save(
                accountId,
                request.bookmarks().stream()
                        .map(SaveBookmarkRequest::toNewBookmark)
                        .toList()));
    }

    @Operation(
            summary = "Find out which websites I have",
            description =
                    "Before an import, at most 1,000 at once. The answer says for each address if the user has a bookmark of"
                            + " it, in the same order. Bookmarks in the trash do not count.")
    @ApiErrors(TooManyRequestsException.class)
    @PostMapping("/check")
    KnownBookmarksResponse checkBookmarks(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody CheckBookmarksRequest request) {

        return new KnownBookmarksResponse(bookmarks.findKnown(accountId, request.urls()));
    }
}
