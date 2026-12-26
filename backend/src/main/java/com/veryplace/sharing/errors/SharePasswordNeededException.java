package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Not 401, because that means "log in first" and a visitor needs no account. */
public class SharePasswordNeededException extends ApiException {

    public SharePasswordNeededException() {
        super(HttpStatus.FORBIDDEN, "SHARE_PASSWORD_NEEDED", "This link needs a password.");
    }
}
