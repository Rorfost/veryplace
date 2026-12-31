package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SectionNotFoundException extends ApiException {

    SectionNotFoundException() {
        super(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "This section does not exist anymore.");
    }
}
