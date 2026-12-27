package com.veryplace.account.internal.block;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only for a user who typed the right password. Nobody else may learn that this account is blocked. */
public class AccountBlockedException extends ApiException {

    /** @param explanation see {@link BlockExplanation} */
    AccountBlockedException(String explanation) {
        super(HttpStatus.FORBIDDEN, "ACCOUNT_BLOCKED", explanation);
    }
}
