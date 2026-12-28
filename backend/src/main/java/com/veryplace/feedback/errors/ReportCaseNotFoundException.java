package com.veryplace.feedback.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** It never existed, or it was too old. */
public class ReportCaseNotFoundException extends ApiException {

    public ReportCaseNotFoundException() {
        super(HttpStatus.NOT_FOUND, "REPORT_CASE_NOT_FOUND", "This report does not exist anymore.");
    }
}
