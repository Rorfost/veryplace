package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only its owner gets this answer. For everyone else, the collection does not exist. */
public class CollectionNotSharedException extends ApiException {

    CollectionNotSharedException() {
        super(HttpStatus.NOT_FOUND, "COLLECTION_NOT_SHARED", "This collection has no link. Share it first.");
    }
}
