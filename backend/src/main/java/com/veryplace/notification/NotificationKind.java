package com.veryplace.notification;

/** Why a user gets a message. The database has the same list. */
public enum NotificationKind {
    TASK_REMINDER,

    /** Somebody sent things for a collection. The titles are our own sentences. */
    WAITING_THINGS
}
