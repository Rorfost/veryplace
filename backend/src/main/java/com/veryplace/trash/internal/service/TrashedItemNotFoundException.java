package com.veryplace.trash.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TrashedItemNotFoundException extends ApiException {

    TrashedItemNotFoundException() {
        super(HttpStatus.NOT_FOUND, "TRASHED_ITEM_NOT_FOUND", "This item is not in your trash.");
    }
}
