package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Not the same as {@link SharedItemBlockedException}, because the page must say that the warning comes from Google. */
public class SharedItemDangerousException extends ApiException {

    public SharedItemDangerousException() {
        super(HttpStatus.GONE, "SHARED_ITEM_DANGEROUS", "This link may lead to a dangerous website.");
    }
}
