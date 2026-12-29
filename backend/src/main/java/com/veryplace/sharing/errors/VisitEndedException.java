package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also when the key is wrong. */
public class VisitEndedException extends ApiException {

    public VisitEndedException() {
        super(HttpStatus.GONE, "VISIT_ENDED", "Too much time has passed. Open the link again.");
    }
}
