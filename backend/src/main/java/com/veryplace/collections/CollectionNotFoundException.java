package com.veryplace.collections;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CollectionNotFoundException extends ApiException {

    public CollectionNotFoundException() {
        super(HttpStatus.NOT_FOUND, "COLLECTION_NOT_FOUND", "This collection does not exist.");
    }
}
