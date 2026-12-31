package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SharedItemNotOpenYetException extends ApiException {

    public SharedItemNotOpenYetException() {
        super(HttpStatus.FORBIDDEN, "SHARED_ITEM_NOT_OPEN_YET", "This link does not open yet. Come back later.");
    }
}
