package com.veryplace.sharing.internal.links;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class LinkTargetTooLongException extends ApiException {

    LinkTargetTooLongException() {
        super(
                HttpStatus.BAD_REQUEST,
                "LINK_TARGET_TOO_LONG",
                "This address is too long. It can have at most 2,048 characters.");
    }
}
