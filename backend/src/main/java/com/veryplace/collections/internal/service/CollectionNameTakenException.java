package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CollectionNameTakenException extends ApiException {

    CollectionNameTakenException() {
        super(HttpStatus.CONFLICT, "COLLECTION_NAME_TAKEN", "You already have a collection with this name.");
    }
}
