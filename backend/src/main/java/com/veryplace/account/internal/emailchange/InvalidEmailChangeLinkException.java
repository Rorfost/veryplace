package com.veryplace.account.internal.emailchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The same error for an old, used or unknown link, and when another account got the address in the meantime. */
class InvalidEmailChangeLinkException extends ApiException {

    InvalidEmailChangeLinkException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_EMAIL_CHANGE_LINK",
                "This link is no longer valid. Change your email again in the settings.");
    }
}
