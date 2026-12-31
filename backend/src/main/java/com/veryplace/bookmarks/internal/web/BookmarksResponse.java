package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkPage;
import com.veryplace.collections.CollectionName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record BookmarksResponse(
        List<BookmarkResponse> items,
        @Schema(nullable = true) UUID nextCursor) {

    static BookmarksResponse from(BookmarkPage page, Map<UUID, List<CollectionName>> inCollections) {
        return new BookmarksResponse(
                page.bookmarks().stream()
                        .map(bookmark -> BookmarkResponse.from(bookmark, inCollections))
                        .toList(),
                page.nextCursor());
    }
}
