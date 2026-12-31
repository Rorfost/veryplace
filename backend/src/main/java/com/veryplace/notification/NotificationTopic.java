package com.veryplace.notification;

/** A group of emails that a user can turn off in the settings. */
public enum NotificationTopic {
    /** Somebody gave me something, or finished something of mine. */
    WORK,
    VOTES,
    /** Other people sent something for a collection. */
    WAITING_THINGS,
    /** Something is new in a collection that I follow. */
    FOLLOWS
}
