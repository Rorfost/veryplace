package com.veryplace.community.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class CannotPublishYetException extends ApiException {

    public CannotPublishYetException() {
        super(
                HttpStatus.CONFLICT,
                "CANNOT_PUBLISH_YET",
                "First turn your public profile on, and give the collection a link that is open for everybody.");
    }
}
