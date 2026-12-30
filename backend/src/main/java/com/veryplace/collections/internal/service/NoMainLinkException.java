package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The first link comes from the share box. */
public class NoMainLinkException extends ApiException {

    public NoMainLinkException() {
        super(HttpStatus.CONFLICT, "NO_LINK_YET", "Create a link in the share box first. Then you can add more links.");
    }
}
