package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Not 401, because that means "log in first" and a visitor needs no account. */
public class SharePasswordNeededException extends ApiException {

    SharePasswordNeededException() {
        super(HttpStatus.FORBIDDEN, "SHARE_PASSWORD_NEEDED", "This link needs a password.");
    }
}
