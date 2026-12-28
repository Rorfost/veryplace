package com.veryplace.tags.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyTagsException extends ApiException {

    TooManyTagsException() {
        super(HttpStatus.CONFLICT, "TOO_MANY_TAGS", "You can have up to 500 tags. Delete one that you do not need.");
    }
}
