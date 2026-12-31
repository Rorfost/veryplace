package com.veryplace.profiles.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidProfileLinkException extends ApiException {

    InvalidProfileLinkException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE_LINK",
                "One of the links is not a website or an email address. Check them and try again.");
    }
}
