package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Has its own code, because the visitor should tell the owner when somebody else was faster. */
public class SecretAlreadyOpenedException extends ApiException {

    SecretAlreadyOpenedException() {
        super(
                HttpStatus.GONE,
                "SECRET_ALREADY_OPENED",
                "This secret was already opened and is gone. If that was not you, tell the person who sent it.");
    }
}
