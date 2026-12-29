package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CollectionFullException extends ApiException {

    CollectionFullException() {
        super(
                HttpStatus.CONFLICT,
                "COLLECTION_FULL",
                "A collection can have up to 500 things. Make a second one for the rest.");
    }
}
