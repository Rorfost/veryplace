package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class PersonNotInListException extends ApiException {

    PersonNotInListException() {
        super(HttpStatus.NOT_FOUND, "PERSON_NOT_IN_LIST", "This person has no access anymore.");
    }
}
