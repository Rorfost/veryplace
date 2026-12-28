package com.veryplace.admin.internal.users;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Otherwise one wrong click could lock the only admin out. */
class OwnAccountException extends ApiException {

    OwnAccountException() {
        super(HttpStatus.CONFLICT, "OWN_ACCOUNT", "This is your own account. Change it in your settings.");
    }
}
