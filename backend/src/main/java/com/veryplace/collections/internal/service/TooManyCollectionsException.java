package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyCollectionsException extends ApiException {

    TooManyCollectionsException() {
        super(
                HttpStatus.CONFLICT,
                "TOO_MANY_COLLECTIONS",
                "You can have up to 200 collections. Delete one that you do not need.");
    }
}
