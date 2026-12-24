package com.veryplace.account.internal.username;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class UsernameChangedRecentlyException extends ApiException {

    UsernameChangedRecentlyException() {
        super(
                HttpStatus.CONFLICT,
                "USERNAME_CHANGED_RECENTLY",
                "You can choose a new username only once every 30 days. Until then, you can take your old one back.");
    }
}
