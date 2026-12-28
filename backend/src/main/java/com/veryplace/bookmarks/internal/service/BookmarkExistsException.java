package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only for a change. Who saves the same website again gets the bookmark that is there already. */
public class BookmarkExistsException extends ApiException {

    BookmarkExistsException() {
        super(HttpStatus.CONFLICT, "BOOKMARK_EXISTS", "You already have a bookmark for this website.");
    }
}
