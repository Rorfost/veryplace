package com.veryplace.feedback.internal.reports;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** "Something else" says nothing without them. */
class ReportDetailsNeededException extends ApiException {

    ReportDetailsNeededException() {
        super(HttpStatus.BAD_REQUEST, "REPORT_DETAILS_NEEDED", "Write what is wrong.");
    }
}
