package com.veryplace.bookmarks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidBookmarkAddressException extends ApiException {

    InvalidBookmarkAddressException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_BOOKMARK_ADDRESS",
                "Enter the address of a public website, such as https://example.com.");
    }
}
