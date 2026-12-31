package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class PlaceNotFoundException extends ApiException {

    PlaceNotFoundException() {
        super(HttpStatus.NOT_FOUND, "PLACE_NOT_FOUND", "This is not in the collection anymore.");
    }
}
