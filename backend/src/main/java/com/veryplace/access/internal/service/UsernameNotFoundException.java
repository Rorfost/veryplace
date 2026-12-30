package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class UsernameNotFoundException extends ApiException {

    UsernameNotFoundException() {
        super(HttpStatus.NOT_FOUND, "USERNAME_NOT_FOUND", "Nobody has this username. Check the spelling.");
    }
}
