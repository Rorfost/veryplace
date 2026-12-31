package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** One thing has enough links. */
public class TooManyLinksException extends ApiException {

    public TooManyLinksException() {
        super(
                HttpStatus.CONFLICT,
                "TOO_MANY_LINKS",
                "One thing can have up to 10 links. Delete a link that you do not need any more.");
    }
}
