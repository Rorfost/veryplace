package com.veryplace.notification;

import java.util.Optional;

/**
 * Why a user gets a message. The database has the same list. Except in {@link #TASK_REMINDER}, the titles are our own
 * sentences and never the words of another person.
 */
public enum NotificationKind {
    TASK_REMINDER(null),
    /** Somebody sent things for a collection. */
    WAITING_THINGS(NotificationTopic.WAITING_THINGS),
    /** A surprise opens in two days. */
    SURPRISE_SOON(NotificationTopic.WAITING_THINGS),
    WORK_GIVEN(NotificationTopic.WORK),
    /** The person chose the time, so it comes always. */
    WORK_REMINDER(null),
    WORK_DONE(NotificationTopic.WORK),
    VOTE_ENDED(NotificationTopic.VOTES),
    VOTE_REMINDER(NotificationTopic.VOTES),
    /** Something is new in a collection that the person follows. It waits when we sent many emails already. */
    COLLECTION_NEWS(NotificationTopic.FOLLOWS);

    private final NotificationTopic topic;

    NotificationKind(NotificationTopic topic) {
        this.topic = topic;
    }

    /** Empty for a message that nobody can turn off, because the person asked for exactly this one. */
    public Optional<NotificationTopic> topic() {
        return Optional.ofNullable(topic);
    }
}
