package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class OwnAccessException extends ApiException {

    OwnAccessException() {
        super(HttpStatus.BAD_REQUEST, "OWN_ACCESS", "This is yours, so you can do everything already.");
    }
}
