package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyPeopleException extends ApiException {

    TooManyPeopleException() {
        super(
                HttpStatus.CONFLICT,
                "TOO_MANY_PEOPLE",
                "%d people can have access. Remove somebody first.".formatted(PeopleService.MAX_PEOPLE));
    }
}
