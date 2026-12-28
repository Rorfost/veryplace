package com.veryplace.account.internal.emailchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class LinkOfAnotherAccountException extends ApiException {

    LinkOfAnotherAccountException() {
        super(
                HttpStatus.FORBIDDEN,
                "LINK_OF_ANOTHER_ACCOUNT",
                "This link belongs to another account. Log out, and log in with the account that asked for it.");
    }
}
