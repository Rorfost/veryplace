package com.veryplace.account.internal.deletion;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The same error for an old, used or unknown link. */
class InvalidRestoreLinkException extends ApiException {

    InvalidRestoreLinkException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_RESTORE_LINK",
                "This link is no longer valid. Try to log in. If your account is still deleted, we send you a new link.");
    }
}
