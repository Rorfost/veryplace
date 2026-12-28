package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record BookmarksResponse(
        List<BookmarkResponse> items,
        @Schema(nullable = true) UUID nextCursor) {

    static BookmarksResponse from(BookmarkPage page) {
        return new BookmarksResponse(
                page.bookmarks().stream().map(BookmarkResponse::from).toList(), page.nextCursor());
    }
}
