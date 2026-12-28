package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.persistence.BookmarkFolderEntity;
import java.util.UUID;

record BookmarkFolderResponse(UUID id, String name) {

    static BookmarkFolderResponse from(BookmarkFolderEntity folder) {
        return new BookmarkFolderResponse(folder.getId(), folder.getName());
    }
}
