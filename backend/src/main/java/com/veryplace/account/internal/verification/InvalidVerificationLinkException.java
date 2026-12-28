package com.veryplace.account.internal.verification;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The same error for an old, used or unknown link. */
class InvalidVerificationLinkException extends ApiException {

    InvalidVerificationLinkException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_LINK", "This link is no longer valid. Ask for a new one.");
    }
}
