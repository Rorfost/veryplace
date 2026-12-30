package com.veryplace.profiles.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class ProfileThingNotFoundException extends ApiException {

    ProfileThingNotFoundException() {
        super(HttpStatus.NOT_FOUND, "PROFILE_THING_NOT_FOUND", "This does not exist, or it has no link yet.");
    }
}
