package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for a thing of somebody else, so nobody can find out which things exist. */
public class ThingNotFoundException extends ApiException {

    public ThingNotFoundException() {
        super(HttpStatus.NOT_FOUND, "THING_NOT_FOUND", "This does not exist anymore.");
    }
}
