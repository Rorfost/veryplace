package com.veryplace.notification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * One message to one user, about one or more things of the same kind.
 *
 * @param items at least one, in the order for the user
 * @param stopPath the page that stops these messages with one click and without a login. {@code null} for a kind that has only
 *     the settings
 */
public record Notification(UUID accountId, NotificationKind kind, List<Item> items, String stopPath) {

    public Notification {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("A message needs something to say");
        }

        items = List.copyOf(items);
    }

    public Notification(UUID accountId, NotificationKind kind, List<Item> items) {
        this(accountId, kind, items, null);
    }

    /**
     * One thing in the message.
     *
     * @param sourceId the ID of the thing. Together with the moment, it stops us from sending the same message again
     * @param dueAt the moment that the user chose for this message
     * @param title what the user called the thing, on one line
     * @param details more in one sentence, such as "Due on 15 June 2030 at 10:00". May be empty
     * @param path the page of our website about it, such as "/collections/1". May be empty
     */
    public record Item(UUID sourceId, Instant dueAt, String title, String details, String path) {

        public Item(UUID sourceId, Instant dueAt, String title, String details) {
            this(sourceId, dueAt, title, details, null);
        }

        /** Leaves out the title, because it is private and this could appear in the logs. */
        @Override
        public String toString() {
            return "Item[sourceId=%s, dueAt=%s]".formatted(sourceId, dueAt);
        }
    }
}
