package com.veryplace.sharing.internal.guests;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class GuestSharingOffException extends ApiException {

    GuestSharingOffException() {
        super(HttpStatus.FORBIDDEN, "GUEST_SHARING_OFF", "You need an account to share something. It is free.");
    }
}
