package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class EditingNotPossibleException extends ApiException {

    public EditingNotPossibleException() {
        super(HttpStatus.BAD_REQUEST, "EDITING_NOT_POSSIBLE", "Other people can only view this, not edit it.");
    }
}
