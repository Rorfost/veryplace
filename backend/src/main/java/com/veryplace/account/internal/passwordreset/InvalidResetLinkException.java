package com.veryplace.account.internal.passwordreset;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The same error for an old, used or unknown link. */
class InvalidResetLinkException extends ApiException {

    InvalidResetLinkException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_RESET_LINK", "This link is no longer valid. Ask for a new one.");
    }
}
