package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only about the own items of the user. Other users can have the same name. */
public class ShareNameTakenException extends ApiException {

    ShareNameTakenException() {
        super(HttpStatus.CONFLICT, "SHARE_NAME_TAKEN", "You already use this name. Choose another one.");
    }
}
