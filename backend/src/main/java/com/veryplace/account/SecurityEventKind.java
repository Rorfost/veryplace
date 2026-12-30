package com.veryplace.account;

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

    /** The ZIP file with everything. See the module {@code export}. */
    DATA_DOWNLOADED,

    // Another person got a right to a thing of this user. The history never says who or which thing.
    ACCESS_GIVEN,
    ACCESS_CHANGED,
    ACCESS_TAKEN_AWAY,

    ACCOUNT_DELETED,
    ACCOUNT_RESTORED,

    // What the admin did with the account of a user. "US" is VeryPlace.
    DEVICE_LOGGED_OUT_BY_US,
    ALL_DEVICES_LOGGED_OUT_BY_US,
    ACCOUNT_BLOCKED,
    ACCOUNT_UNBLOCKED,

    /** The user must choose another one, when it was the current username. */
    USERNAME_REMOVED,
    PHOTO_REMOVED,
    ACCOUNT_DELETED_BY_US,
    ACCOUNT_RESTORED_BY_US,

    /** Only in the history of the admin. */
    ADMIN_AREA_OPENED
}
