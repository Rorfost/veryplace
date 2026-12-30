package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectingRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notification.Notification;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.Notifications;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Tells owners about waiting things, and deletes the ones that waited too long. */
@Component
@RequiredArgsConstructor
class WaitingThingJobs {

    private static final String SEND = "send-waiting-things";
    private static final String SURPRISE = "send-surprises";

    /** The website says it too. */
    private static final Duration KEPT_FOR = Duration.ofDays(30);

    /** Before the day of a surprise. */
    private static final Duration TIME_TO_LOOK = Duration.ofDays(2);

    private static final Duration ONE_DAY = Duration.ofDays(1);

    /** Somebody who sends ten photos should not cause an email about the first one. */
    private static final Duration TIME_TO_SEND_MORE = Duration.ofMinutes(15);

    private static final int OWNERS_AT_ONCE = 500;

    private final CollectingRepository collecting;
    private final SharingService sharing;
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

    /** The last chance to keep something for a surprise. The module "notification" sends the same message only once. */
    @BackgroundJob(SURPRISE)
    void tellAboutSurprises() {
        Map<UUID, SharingService.OpeningLink> surprises =
                sharing
                        .findOpeningBefore(
                                SharedItemKind.COLLECTION, Instant.now().plus(TIME_TO_LOOK))
                        .stream()
                        .filter(link -> collecting.countPeople(link.contentId()) > 0)
                        .collect(Collectors.toMap(
                                SharingService.OpeningLink::contentId, Function.identity(), (first, _) -> first));

        dueWork.run(SURPRISE, List.copyOf(surprises.keySet()), id -> tellAboutSurprise(surprises.get(id)));
    }

    private void tellAboutSurprise(SharingService.OpeningLink link) {
        int people = collecting.countPeople(link.contentId());
        int waiting = collecting.countWaiting(link.contentId());
        String title = "%s added something. %s for you."
                .formatted(
                        people == 1 ? "1 person" : people + " people",
                        waiting == 1 ? "1 thing waits" : waiting + " things wait");

        notifications.send(new Notification(
                link.ownerId(),
                NotificationKind.SURPRISE_SOON,
                List.of(new Notification.Item(
                        link.itemId(), link.opensAt(), title, null, "/collections/" + link.contentId()))));
    }

    @BackgroundJob("delete-old-waiting-things")
    void deleteOld() {
        collecting.deleteFromBefore(Instant.now().minus(KEPT_FOR));
    }
}
