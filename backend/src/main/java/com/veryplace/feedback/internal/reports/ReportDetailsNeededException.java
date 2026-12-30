package com.veryplace.feedback.internal.reports;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** "Something else" says nothing without them, and neither does a report about a thing that the admin cannot see. */
class ReportDetailsNeededException extends ApiException {

    ReportDetailsNeededException() {
        super(HttpStatus.BAD_REQUEST, "REPORT_DETAILS_NEEDED", "Write what is wrong.");
    }
}
