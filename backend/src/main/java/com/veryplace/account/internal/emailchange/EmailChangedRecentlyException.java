package com.veryplace.account.internal.emailchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class EmailChangedRecentlyException extends ApiException {

    EmailChangedRecentlyException() {
        super(HttpStatus.CONFLICT, "EMAIL_CHANGED_RECENTLY", "You can change your email only once every 7 days.");
    }
}
