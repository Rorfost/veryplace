package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class HarmfulFileException extends ApiException {

    HarmfulFileException() {
        super(HttpStatus.BAD_REQUEST, "HARMFUL_FILE", "This file contains a virus, so we did not keep it.");
    }
}
