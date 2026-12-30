package com.veryplace.collections;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CollectionFullException extends ApiException {

    public CollectionFullException() {
        super(
                HttpStatus.CONFLICT,
                "COLLECTION_FULL",
                "A collection can have up to 500 things. Make a second one for the rest.");
    }
}
