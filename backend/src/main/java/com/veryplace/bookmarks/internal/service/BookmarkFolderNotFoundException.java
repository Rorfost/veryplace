package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the folder of another user. */
public class BookmarkFolderNotFoundException extends ApiException {

    BookmarkFolderNotFoundException() {
        super(HttpStatus.NOT_FOUND, "BOOKMARK_FOLDER_NOT_FOUND", "This folder does not exist. Maybe it was deleted.");
    }
}
