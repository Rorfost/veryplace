package com.veryplace.email;

/** The email was not sent. The message never holds the address or the text of the email, so it is safe to log. */
public class EmailException extends RuntimeException {

    public EmailException(String message) {
        super(message);
    }
}
