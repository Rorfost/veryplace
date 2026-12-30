package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectingRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notification.Notification;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.Notifications;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Tells owners about waiting things, and deletes the ones that waited too long. */
@Component
@RequiredArgsConstructor
class WaitingThingJobs {

    private static final String SEND = "send-waiting-things";

    /** The website says it too. */
    private static final Duration KEPT_FOR = Duration.ofDays(30);

    private static final Duration ONE_DAY = Duration.ofDays(1);

    /** Somebody who sends ten photos should not cause an email about the first one. */
    private static final Duration TIME_TO_SEND_MORE = Duration.ofMinutes(15);

    private static final int OWNERS_AT_ONCE = 500;

    private final CollectingRepository collecting;
    private final Notifications notifications;
    private final DueWork dueWork;

    /** An owner gets at most one message each day, about all collections together. */
    @BackgroundJob(SEND)
    void tellOwners() {
        Instant now = Instant.now();

        dueWork.run(
                SEND,
                collecting.findOwnersToTell(now.minus(TIME_TO_SEND_MORE), now.minus(ONE_DAY), OWNERS_AT_ONCE),
                this::tell);
    }

    private void tell(UUID ownerId) {
        Instant now = Instant.now();
        List<Notification.Item> items = collecting.findWaitingOf(ownerId).stream()
                .map(collection ->
                        new Notification.Item(collection.collectionId(), now, describe(collection.waiting()), null))
                .toList();

        if (items.isEmpty() || notifications.send(new Notification(ownerId, NotificationKind.WAITING_THINGS, items))) {
            collecting.rememberEmail(ownerId, now);
        }
    }

    /** Without the name of the collection, because our email account keeps a copy of every email. */
    private static String describe(long waiting) {
        return waiting == 1
                ? "1 thing waits in one of your collections."
                : "%d things wait in one of your collections.".formatted(waiting);
    }

    @BackgroundJob("delete-old-waiting-things")
    void deleteOld() {
        collecting.deleteFromBefore(Instant.now().minus(KEPT_FOR));
    }
}
