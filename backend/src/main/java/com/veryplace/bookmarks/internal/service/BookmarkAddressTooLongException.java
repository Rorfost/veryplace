package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class BookmarkAddressTooLongException extends ApiException {

    BookmarkAddressTooLongException() {
        super(
                HttpStatus.BAD_REQUEST,
                "BOOKMARK_ADDRESS_TOO_LONG",
                "This address is too long. It can have at most 2,048 characters.");
    }
}
