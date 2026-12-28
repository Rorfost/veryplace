package com.veryplace.account.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The admin looks at an old page. For example, the user deleted the account in the meantime. */
public class UserChangedException extends ApiException {

    public UserChangedException() {
        super(
                HttpStatus.CONFLICT,
                "USER_CHANGED",
                "This is not possible anymore, because the account changed. Look at it again.");
    }
}
