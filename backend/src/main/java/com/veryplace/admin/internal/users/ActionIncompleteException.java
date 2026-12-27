package com.veryplace.admin.internal.users;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class ActionIncompleteException extends ApiException {

    ActionIncompleteException() {
        super(HttpStatus.BAD_REQUEST, "ACTION_INCOMPLETE", "Something is missing. Say why, and fill in every field.");
    }
}
