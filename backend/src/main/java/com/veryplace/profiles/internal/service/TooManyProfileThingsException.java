package com.veryplace.profiles.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyProfileThingsException extends ApiException {

    TooManyProfileThingsException() {
        super(
                HttpStatus.CONFLICT,
                "TOO_MANY_PROFILE_THINGS",
                "Your profile can show %d things. Take one away first.".formatted(ThingsOnProfile.MAX_THINGS));
    }
}
