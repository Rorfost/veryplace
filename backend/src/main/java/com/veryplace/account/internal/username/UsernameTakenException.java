package com.veryplace.account.internal.username;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Someone uses this username or has it reserved, or it is one that we keep for ourselves. */
class UsernameTakenException extends ApiException {

    UsernameTakenException() {
        super(HttpStatus.CONFLICT, "USERNAME_TAKEN", "This username is not available. Choose another one.");
    }
}
