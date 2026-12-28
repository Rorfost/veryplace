package com.veryplace.tags.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TagNameTakenException extends ApiException {

    TagNameTakenException() {
        super(HttpStatus.CONFLICT, "TAG_NAME_TAKEN", "You already have a tag with this name. Choose another one.");
    }
}
