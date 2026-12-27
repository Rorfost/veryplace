package com.veryplace.account;

/** Each account has only one of these. */
public enum UserStatus {
    ACTIVE,

    /** Somebody signed up, but did not confirm the email yet. */
    WAITING,

    /** VeryPlace stopped the account. Nobody can log in to it, and its shared links stop. */
    BLOCKED,

    /** Can be blocked too. The account stays for some time, so its owner can restore it. */
    DELETED
}
