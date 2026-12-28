package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class BookmarkFolderNameTakenException extends ApiException {

    BookmarkFolderNameTakenException() {
        super(
                HttpStatus.CONFLICT,
                "BOOKMARK_FOLDER_NAME_TAKEN",
                "You already have a folder with this name. Choose another one.");
    }
}
