package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class PersonNotBlockedException extends ApiException {

    public PersonNotBlockedException() {
        super(HttpStatus.NOT_FOUND, "PERSON_NOT_BLOCKED", "You have not blocked this person.");
    }
}
