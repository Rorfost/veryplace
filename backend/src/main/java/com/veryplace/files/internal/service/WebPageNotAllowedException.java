package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Our storage service saves a web page but never gives it back. See No. 61 in docs/DECISIONS.md. */
public class WebPageNotAllowedException extends ApiException {

    WebPageNotAllowedException() {
        super(
                HttpStatus.BAD_REQUEST,
                "WEB_PAGE_NOT_ALLOWED",
                "We cannot keep a web page (HTML). Put it in a ZIP file and upload that.");
    }
}
