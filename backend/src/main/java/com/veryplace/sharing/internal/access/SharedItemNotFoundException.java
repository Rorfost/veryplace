package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the item of another user, when someone wants to change it. */
public class SharedItemNotFoundException extends ApiException {

    public SharedItemNotFoundException() {
        super(
                HttpStatus.NOT_FOUND,
                "SHARED_ITEM_NOT_FOUND",
                "This link does not exist. Check that you have the complete address.");
    }
}
