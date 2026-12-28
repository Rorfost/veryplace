package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the bookmark of another user and for a bookmark in the trash. */
public class BookmarkNotFoundException extends ApiException {

    BookmarkNotFoundException() {
        super(HttpStatus.NOT_FOUND, "BOOKMARK_NOT_FOUND", "This bookmark does not exist. Maybe it was deleted.");
    }
}
