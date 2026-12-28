package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Many attacks start with a link to a program. See No. 63 in docs/DECISIONS.md. */
public class ProgramNotShareableException extends ApiException {

    ProgramNotShareableException() {
        super(
                HttpStatus.BAD_REQUEST,
                "PROGRAM_NOT_SHAREABLE",
                "Files of this type can run as a program and harm a device, so they cannot have a link. You can still keep"
                        + " them here.");
    }
}
