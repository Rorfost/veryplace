package com.veryplace.sharing.internal.links;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidLinkTargetException extends ApiException {

    InvalidLinkTargetException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_LINK_TARGET",
                "Enter the address of a public website, such as https://example.com.");
    }
}
