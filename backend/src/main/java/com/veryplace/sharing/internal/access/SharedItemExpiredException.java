package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SharedItemExpiredException extends ApiException {

    public SharedItemExpiredException() {
        super(
                HttpStatus.GONE,
                "SHARED_ITEM_EXPIRED",
                "This link has expired. Ask the person who sent it for a new one.");
    }
}
