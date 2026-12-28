package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class UsernameNeededException extends ApiException {

    public UsernameNeededException() {
        super(HttpStatus.FORBIDDEN, "USERNAME_NEEDED", "Choose a username first. It is a part of the link.");
    }
}
