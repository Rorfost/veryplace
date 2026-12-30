package com.veryplace.account.internal.google;

/**
 * Why a login with Google did not work. The login page gets the name in its address and explains it to the user, so do
 * not change a name later.
 */
enum GoogleLoginProblem {
    /** We have no keys from Google in our settings. */
    GOOGLE_LOGIN_OFF,

    /** The user went back on Google's page. */
    GOOGLE_LOGIN_CANCELLED,

    /** Anything that the user can only solve by trying again. */
    GOOGLE_LOGIN_FAILED,

    GOOGLE_EMAIL_NOT_VERIFIED,

    /** There is an account with this email, but Google cannot be sure who owns the address today. */
    PASSWORD_LOGIN_NEEDED,

    /** The account with this email already uses another Google account. */
    OTHER_GOOGLE_ACCOUNT,

    ACCOUNT_DELETED,

    /** VeryPlace stopped the account. The owner got an email with the reason. */
    ACCOUNT_BLOCKED,

    /** This person has no account yet, and the admin turned new accounts off for a time. */
    SIGN_UP_OFF,

    TOO_MANY_REQUESTS
}
