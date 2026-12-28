package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.persistence.BookmarkFolder;
import java.util.List;

/** All folders at once, because nobody has many. */
record BookmarkFoldersResponse(List<BookmarkFolderPreviewResponse> items) {

    static BookmarkFoldersResponse from(List<BookmarkFolder> folders) {
        return new BookmarkFoldersResponse(
                folders.stream().map(BookmarkFolderPreviewResponse::from).toList());
    }
}
