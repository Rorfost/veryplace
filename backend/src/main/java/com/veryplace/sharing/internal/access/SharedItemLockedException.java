package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** For the owner of a blocked item. Otherwise someone could hide what they shared. */
public class SharedItemLockedException extends ApiException {

    SharedItemLockedException() {
        super(
                HttpStatus.FORBIDDEN,
                "SHARED_ITEM_LOCKED",
                "VeryPlace blocked this link, so you cannot change or delete it.");
    }
}
