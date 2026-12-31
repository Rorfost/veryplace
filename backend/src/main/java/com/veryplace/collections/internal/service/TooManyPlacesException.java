package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyPlacesException extends ApiException {

    TooManyPlacesException() {
        super(HttpStatus.CONFLICT, "TOO_MANY_PLACES", "A thing can be in up to 20 collections.");
    }
}
