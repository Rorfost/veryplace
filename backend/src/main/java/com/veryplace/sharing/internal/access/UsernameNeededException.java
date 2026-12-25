package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class UsernameNeededException extends ApiException {

    UsernameNeededException() {
        super(HttpStatus.FORBIDDEN, "USERNAME_NEEDED", "Choose a username first. It is a part of the link.");
    }
}
