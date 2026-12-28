package com.veryplace.tags.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the tag of another user. */
public class TagNotFoundException extends ApiException {

    TagNotFoundException() {
        super(HttpStatus.NOT_FOUND, "TAG_NOT_FOUND", "This tag does not exist. Maybe it was deleted.");
    }
}
