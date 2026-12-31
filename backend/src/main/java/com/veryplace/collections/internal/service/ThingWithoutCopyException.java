package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class ThingWithoutCopyException extends ApiException {

    ThingWithoutCopyException() {
        super(
                HttpStatus.CONFLICT,
                "THING_WITHOUT_COPY",
                "Short links and texts cannot go into a collection of somebody else. Save the address as a website"
                        + " instead.");
    }
}
