package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManySectionsException extends ApiException {

    TooManySectionsException() {
        super(HttpStatus.CONFLICT, "TOO_MANY_SECTIONS", "A collection can have up to 50 sections.");
    }
}
