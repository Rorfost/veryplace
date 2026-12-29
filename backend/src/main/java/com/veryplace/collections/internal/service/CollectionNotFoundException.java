package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CollectionNotFoundException extends ApiException {

    CollectionNotFoundException() {
        super(HttpStatus.NOT_FOUND, "COLLECTION_NOT_FOUND", "This collection does not exist.");
    }
}
