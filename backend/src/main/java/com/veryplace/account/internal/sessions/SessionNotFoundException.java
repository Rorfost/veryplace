package com.veryplace.account.internal.sessions;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class SessionNotFoundException extends ApiException {

    SessionNotFoundException() {
        super(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "This device is already logged out.");
    }
}
