package com.veryplace.account.internal.emailchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The same error for an old, used or unknown link. */
class InvalidUndoLinkException extends ApiException {

    InvalidUndoLinkException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_UNDO_LINK", "This link is no longer valid.");
    }
}
