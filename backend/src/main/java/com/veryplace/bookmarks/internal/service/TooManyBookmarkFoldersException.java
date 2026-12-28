package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyBookmarkFoldersException extends ApiException {

    TooManyBookmarkFoldersException() {
        super(
                HttpStatus.CONFLICT,
                "TOO_MANY_BOOKMARK_FOLDERS",
                "You can have up to 200 folders. Delete one that you do not need.");
    }
}
