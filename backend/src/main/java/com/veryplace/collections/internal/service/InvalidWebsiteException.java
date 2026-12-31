package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidWebsiteException extends ApiException {

    public InvalidWebsiteException() {
        super(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_WEBSITE", "This is not the address of a public website.");
    }
}
