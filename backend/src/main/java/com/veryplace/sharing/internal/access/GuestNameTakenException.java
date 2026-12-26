package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for names that no guest can have, such as "login" or a username. */
public class GuestNameTakenException extends ApiException {

    GuestNameTakenException() {
        super(
                HttpStatus.CONFLICT,
                "GUEST_NAME_TAKEN",
                "This name is taken. Choose another one, or use it under your own username with a free account.");
    }
}
