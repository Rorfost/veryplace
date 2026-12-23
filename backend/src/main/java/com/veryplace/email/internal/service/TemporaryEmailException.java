package com.veryplace.email.internal.service;

import com.veryplace.email.EmailException;

/** A problem that can be gone in a few seconds, such as a slow network. */
public class TemporaryEmailException extends EmailException {

    public TemporaryEmailException(String message) {
        super(message);
    }
}
