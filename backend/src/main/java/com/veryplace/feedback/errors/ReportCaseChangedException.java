package com.veryplace.feedback.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Somebody changed the item or decided something after the admin opened the page. */
public class ReportCaseChangedException extends ApiException {

    public ReportCaseChangedException() {
        super(
                HttpStatus.CONFLICT,
                "REPORT_CASE_CHANGED",
                "Something changed in the meantime. Look at the report again.");
    }
}
