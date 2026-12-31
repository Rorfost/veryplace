package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CopiesOffException extends ApiException {

    CopiesOffException() {
        super(HttpStatus.FORBIDDEN, "COPIES_OFF", "The owner does not want that people save a copy of this.");
    }
}
