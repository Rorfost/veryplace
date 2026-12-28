package com.veryplace.account.internal.login;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only for a user who typed the right password. Nobody else may learn that this account was deleted. */
class AccountCanBeRestoredException extends ApiException {

    AccountCanBeRestoredException() {
        super(
                HttpStatus.FORBIDDEN,
                "ACCOUNT_DELETED",
                "This account was deleted, but you can still restore it. Open the link that we sent to your email.");
    }
}
