package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for a thing of another user, for a thing in the trash, and for a kind that people reach only in a collection. */
public class SharedThingNotFoundException extends ApiException {

    SharedThingNotFoundException() {
        super(HttpStatus.NOT_FOUND, "SHARED_THING_NOT_FOUND", "This does not exist. Maybe it was deleted.");
    }
}
