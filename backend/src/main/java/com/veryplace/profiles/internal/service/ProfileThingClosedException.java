package com.veryplace.profiles.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class ProfileThingClosedException extends ApiException {

    ProfileThingClosedException() {
        super(
                HttpStatus.CONFLICT,
                "PROFILE_THING_CLOSED",
                "Only something that everybody can open fits on your profile. Its link must be on, without a password, an end date and a limit.");
    }
}
