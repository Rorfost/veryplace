package com.veryplace.account.internal.shared;

import org.springframework.security.authentication.InsufficientAuthenticationException;

/** Someone can still have an open login after the account was deleted or blocked. Spring Security answers this error with 401. */
public class AccountDeletedException extends InsufficientAuthenticationException {

    public AccountDeletedException() {
        super("This account does not exist anymore");
    }
}
