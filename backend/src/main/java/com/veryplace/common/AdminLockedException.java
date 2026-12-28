package com.veryplace.common;

import org.springframework.http.HttpStatus;

/** Only the admin can get this error. All other users hear that the address does not exist. */
public class AdminLockedException extends ApiException {

    public AdminLockedException() {
        super(HttpStatus.FORBIDDEN, "ADMIN_LOCKED", "The admin area is locked. Open it again to continue.");
    }
}
