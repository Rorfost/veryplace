package com.veryplace.notification;

/** Sends messages to users. Today they are emails. */
public interface Notifications {

    /**
     * Sends one message. Things that the user got already are left out. A user whose account is deleted or blocked, or who turned these messages off, gets
     * nothing, and this is no error.
     *
     * <p>Do not call it inside a transaction, because sending an email can take some seconds.
     *
     * @return false when this user got enough messages for today, and when a message that can wait has to wait. Then try it
     *     again later
     * @throws RuntimeException when the message could not go out. Then try it again later too
     */
    boolean send(Notification notification);
}
