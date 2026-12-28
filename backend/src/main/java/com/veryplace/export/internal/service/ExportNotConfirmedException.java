package com.veryplace.export.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class ExportNotConfirmedException extends ApiException {

    public ExportNotConfirmedException() {
        super(HttpStatus.FORBIDDEN, "EXPORT_NOT_CONFIRMED", "Confirm first that it is you. Then download your data.");
    }
}
