package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** For somebody who adds a file to a collection of another user. It does not say how much space the owner has. */
public class OwnerStorageFullException extends ApiException {

    OwnerStorageFullException() {
        super(
                HttpStatus.CONFLICT,
                "OWNER_STORAGE_FULL",
                "There is no more space for your files in this collection. Its owner can add the file.");
    }
}
