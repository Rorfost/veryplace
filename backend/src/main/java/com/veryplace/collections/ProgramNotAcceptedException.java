package com.veryplace.collections;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The owner did not ask for a program, so it is too dangerous. */
public class ProgramNotAcceptedException extends ApiException {

    public ProgramNotAcceptedException() {
        super(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "PROGRAM_NOT_ACCEPTED",
                "You cannot send a program to a collection. Programs can be dangerous.");
    }
}
