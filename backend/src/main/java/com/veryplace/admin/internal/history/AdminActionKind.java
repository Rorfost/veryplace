package com.veryplace.admin.internal.history;

/** What the admin did. The database and the API use these names, so never change an old one. */
public enum AdminActionKind {
    /** The admin looked at the page of this user. */
    USER_OPENED,

    DEVICE_LOGGED_OUT,
    ALL_DEVICES_LOGGED_OUT,
    PASSWORD_RESET_SENT,
    USER_BLOCKED,
    USER_UNBLOCKED,

    /** Nobody can choose this username again. */
    USERNAME_REMOVED,
    PHOTO_REMOVED,
    CONFIRMATION_SENT,
    PROFILE_STOPPED,
    PROFILE_ALLOWED,
    STORAGE_LIMIT_CHANGED,
    USER_DELETED,
    USER_RESTORED,

    /** The account is gone, so the history has only its ID. */
    USER_DELETED_FOR_GOOD,

    // Decisions about something that people reported
    ITEM_TURNED_OFF,
    ITEM_TURNED_ON,

    /** Nothing was wrong, or the item was gone already. */
    REPORT_CLOSED,

    // Background jobs

    JOB_STARTED,
    /** All emails that failed, and not only one. */
    FAILED_EVENTS_TRIED,

    // Changes for the whole app

    /** The note says which part. */
    SWITCHED_OFF,
    SWITCHED_ON,

    /** The note has the text of the message to everybody. */
    ANNOUNCEMENT_SHOWN,
    ANNOUNCEMENT_REMOVED,

    /** A username of nobody. {@link #USERNAME_REMOVED} is for one that belonged to a user. */
    USERNAME_BANNED,
    USERNAME_ALLOWED
}
