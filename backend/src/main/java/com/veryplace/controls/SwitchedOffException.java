package com.veryplace.controls;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SwitchedOffException extends ApiException {

    public SwitchedOffException() {
        super(HttpStatus.FORBIDDEN, "SWITCHED_OFF", "This is turned off for a short time. Please try again later.");
    }
}
