package com.veryplace.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only for somebody who can open the thing. Everybody else hears that it does not exist. */
public class RightTooLowException extends ApiException {

    RightTooLowException() {
        super(HttpStatus.FORBIDDEN, "RIGHT_TOO_LOW", "You cannot change this. Ask its owner.");
    }
}
