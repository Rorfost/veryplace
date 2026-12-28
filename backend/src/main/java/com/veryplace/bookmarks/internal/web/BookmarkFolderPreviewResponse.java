package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.persistence.BookmarkFolder;
import java.util.UUID;

/**
 * One folder in the list.
 *
 * @param bookmarks how many bookmarks are in the folder
 */
record BookmarkFolderPreviewResponse(UUID id, String name, long bookmarks) {

    static BookmarkFolderPreviewResponse from(BookmarkFolder folder) {
        return new BookmarkFolderPreviewResponse(folder.id(), folder.name(), folder.bookmarks());
    }
}
