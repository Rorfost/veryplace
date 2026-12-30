package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class AddingNeedsLoginException extends ApiException {

    public AddingNeedsLoginException() {
        super(HttpStatus.FORBIDDEN, "ADDING_NEEDS_LOGIN", "Log in to add something to this collection.");
    }
}
