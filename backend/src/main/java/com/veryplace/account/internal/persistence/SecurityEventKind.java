package com.veryplace.account.internal.persistence;

/** What can happen in the security history. The database and the API use these names, so never change an old one. */
public enum SecurityEventKind {
    LOGGED_IN_WITH_PASSWORD,
    LOGGED_IN_WITH_GOOGLE,
    LOGGED_OUT,

    /** The user logged out one of the other devices. */
    DEVICE_LOGGED_OUT,
    OTHER_DEVICES_LOGGED_OUT,

    /** With the current password, in the settings. */
    PASSWORD_CHANGED,

    /** With a link from an email. */
    PASSWORD_RESET,

    EMAIL_CHANGE_REQUESTED,
    EMAIL_CHANGED,

    /** The owner of the old address took the account back. */
    EMAIL_CHANGE_UNDONE,

    /** From now on, Google also opens this account. */
    GOOGLE_CONNECTED,
    USERNAME_CHANGED,

    ACCOUNT_DELETED,
    ACCOUNT_RESTORED,

    /** Only in the history of the admin. */
    ADMIN_AREA_OPENED
}
