package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SharedItemBlockedException extends ApiException {

    SharedItemBlockedException() {
        super(HttpStatus.GONE, "SHARED_ITEM_BLOCKED", "VeryPlace turned off this link because it may be harmful.");
    }
}
