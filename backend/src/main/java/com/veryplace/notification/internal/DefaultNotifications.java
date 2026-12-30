package com.veryplace.notification.internal;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.email.EmailSender;
import com.veryplace.notification.Notification;
import com.veryplace.notification.Notification.Item;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.Notifications;
import com.veryplace.notification.internal.persistence.NotificationEntity;
import com.veryplace.notification.internal.persistence.NotificationRepository;
import com.veryplace.notification.internal.persistence.TopicRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Sends each message as an email.
 *
 * <p>Our email service allows only some hundred emails each day. So these messages have their own limits, and the emails
 * for a login or a new password always have room.
 */
@Component
@RequiredArgsConstructor
class DefaultNotifications implements Notifications {

    static final int MOST_EMAILS_FOR_ONE_USER = 20;
    static final int MOST_EMAILS = 300;

    /** From here on, the messages that can wait do so. The others are more important. */
    static final int MOST_EMAILS_THAT_CAN_WAIT = 200;

    private static final Duration DAY = Duration.ofDays(1);

    private final NotificationRepository notifications;
    private final TopicRepository topics;
    private final NotificationEmails emails;
    private final AccountService accounts;
    private final EmailSender emailSender;

    @Override
    public boolean send(Notification notification) {
        Account account = accounts.findById(notification.accountId()).orElse(null);

        if (account == null || isUnwanted(account.id(), notification.kind())) {
            return true;
        }

        List<Item> newItems = leaveOutOld(notification);

        if (newItems.isEmpty()) {
            return true;
        }

        if (hadEnough(account.id(), notification.kind())) {
            return false;
        }

        emailSender.send(emails.write(
                account.email(),
                new Notification(account.id(), notification.kind(), newItems, notification.stopPath())));
        remember(notification, newItems);

        return true;
    }

    private boolean isUnwanted(UUID accountId, NotificationKind kind) {
        return kind.topic()
                .filter(topic -> topics.findOff(accountId).contains(topic))
                .isPresent();
    }

    /** We sent these before, but the other module could not save that. */
    private List<Item> leaveOutOld(Notification notification) {
        List<UUID> sourceIds = notification.items().stream().map(Item::sourceId).toList();
        Set<Occasion> old = notifications.findAllByKindAndSourceIdIn(notification.kind(), sourceIds).stream()
                .map(sent -> new Occasion(sent.getSourceId(), sent.getDueAt()))
                .collect(Collectors.toSet());

        return notification.items().stream()
                .filter(item -> !old.contains(new Occasion(item.sourceId(), item.dueAt())))
                .toList();
    }

    private boolean hadEnough(UUID accountId, NotificationKind kind) {
        Instant yesterday = Instant.now().minus(DAY);
        long sentToAll = notifications.countEmailsSince(yesterday);

        if (kind == NotificationKind.COLLECTION_NEWS && sentToAll >= MOST_EMAILS_THAT_CAN_WAIT) {
            return true;
        }

        if (sentToAll >= MOST_EMAILS) {
            // An error, because the admin must see this.
            throw new IllegalStateException(
                    "We sent %d messages in one day, so the others wait".formatted(MOST_EMAILS));
        }

        return notifications.countEmailsSince(yesterday, accountId) >= MOST_EMAILS_FOR_ONE_USER;
    }

    private void remember(Notification notification, List<Item> items) {
        Instant now = Instant.now();

        notifications.saveAll(items.stream()
                .map(item -> new NotificationEntity(
                        notification.accountId(), notification.kind(), item.sourceId(), item.dueAt(), now))
                .toList());
    }

    private record Occasion(UUID sourceId, Instant dueAt) {}
}
