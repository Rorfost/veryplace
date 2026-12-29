package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CollectionAlreadySharedException extends ApiException {

    CollectionAlreadySharedException() {
        super(
                HttpStatus.CONFLICT,
                "COLLECTION_ALREADY_SHARED",
                "This collection already has a link. Change that link instead.");
    }
}
