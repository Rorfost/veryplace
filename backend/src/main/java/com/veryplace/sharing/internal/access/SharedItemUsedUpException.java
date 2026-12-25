package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SharedItemUsedUpException extends ApiException {

    SharedItemUsedUpException() {
        super(
                HttpStatus.GONE,
                "SHARED_ITEM_USED_UP",
                "This link was already opened as often as allowed. Ask the person who sent it for a new one.");
    }
}
