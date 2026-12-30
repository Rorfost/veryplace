package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The owner kept or deleted it, or it never was there. */
public class WaitingThingNotFoundException extends ApiException {

    public WaitingThingNotFoundException() {
        super(HttpStatus.NOT_FOUND, "WAITING_THING_NOT_FOUND", "This thing does not wait any more.");
    }
}
