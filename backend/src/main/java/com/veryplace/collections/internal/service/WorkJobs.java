package com.veryplace.collections.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.collections.internal.persistence.Work;
import com.veryplace.collections.internal.persistence.WorkRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notification.Notification;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.Notifications;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The few emails about work. None of them has a word that another person wrote. */
@Component
@RequiredArgsConstructor
class WorkJobs {

    private static final String GIVEN = "send-given-work";
    private static final String REMIND = "send-work-reminders";
    private static final String FINISHED = "send-finished-work";
    /** Somebody who gives five things should not cause five emails. */
    private static final Duration TIME_TO_GIVE_MORE = Duration.ofMinutes(10);

    private static final Duration ONE_DAY = Duration.ofDays(1);
    private static final int PEOPLE_AT_ONCE = 500;
    private static final String MY_WORK_PAGE = "/tasks/given";

    private final WorkRepository work;
    private final WorkService service;
    private final AccountService accounts;
    private final Notifications notifications;
    private final DueWork dueWork;

    @BackgroundJob(value = GIVEN, everyMinutes = 5)
    void tellPeople() {
        dueWork.run(
                GIVEN,
                work.findPeopleToTell(Instant.now().minus(TIME_TO_GIVE_MORE), PEOPLE_AT_ONCE),
                this::tellAboutGiven);
    }

    private void tellAboutGiven(UUID accountId) {
        List<Work> waiting = work.findNotTold(accountId);
        Set<UUID> visible = service.findMine(accountId).stream()
                .map(mine -> mine.work().id())
                .collect(Collectors.toSet());
        Map<UUID, List<Work>> byGiver = waiting.stream()
                .filter(given -> visible.contains(given.id()))
                .collect(Collectors.groupingBy(Work::givenBy, LinkedHashMap::new, Collectors.toList()));
        List<Notification.Item> items = byGiver.entrySet().stream()
                .map(entry -> new Notification.Item(
                        entry.getValue().getLast().id(),
                        entry.getValue().getLast().takenAt(),
                        describe(entry.getKey(), entry.getValue().size()),
                        null,
                        MY_WORK_PAGE))
                .toList();

        if (items.isEmpty() || notifications.send(new Notification(accountId, NotificationKind.WORK_GIVEN, items))) {
            work.markAsTold(waiting.stream().map(Work::id).toList());
        }
    }

    /** The username and not the name, because a name can be any text. */
    private String describe(UUID giverId, int count) {
        String giver =
                accounts.findUsername(giverId).map(username -> "@" + username).orElse("Somebody");

        return count == 1 ? giver + " gave you 1 thing to do." : "%s gave you %d things to do.".formatted(giver, count);
    }

    @BackgroundJob(value = REMIND, everyMinutes = 1)
    void remindPeople() {
        dueWork.run(REMIND, work.findPeopleToRemind(Instant.now(), PEOPLE_AT_ONCE), this::remind);
    }

    /** A collection that is closed or in the trash is not in the own work, so its reminder goes away quietly. */
    private void remind(UUID accountId) {
        Instant now = Instant.now();
        List<Work> due = work.findOf(accountId).stream()
                .filter(mine -> mine.remindAt() != null && !mine.remindAt().isAfter(now))
                .toList();
        Set<UUID> open = service.findMine(accountId).stream()
                .filter(mine -> !mine.isDone())
                .map(mine -> mine.work().id())
                .collect(Collectors.toSet());
        List<Notification.Item> items = due.stream()
                .filter(mine -> open.contains(mine.id()))
                .map(mine -> new Notification.Item(
                        mine.id(), mine.remindAt(), "Something that you have in a collection.", null, MY_WORK_PAGE))
                .toList();

        if (items.isEmpty() || notifications.send(new Notification(accountId, NotificationKind.WORK_REMINDER, items))) {
            due.forEach(mine -> work.changeReminder(mine.id(), null));
        }
    }

    /** Only for a collection where the owner switched it on. */
    @BackgroundJob(FINISHED)
    void tellOwners() {
        dueWork.run(
                FINISHED,
                work.findOwnersOfFinished(Instant.now().minus(ONE_DAY), PEOPLE_AT_ONCE),
                this::tellAboutFinished);
    }

    private void tellAboutFinished(UUID ownerId) {
        Instant now = Instant.now();
        List<Notification.Item> items = work.findFinishedOf(ownerId).stream()
                .map(found -> new Notification.Item(
                        found.collectionId(),
                        now,
                        found.finished() == 1
                                ? "1 thing is done in one of your collections."
                                : "%d things are done in one of your collections.".formatted(found.finished()),
                        null,
                        "/collections/" + found.collectionId()))
                .toList();

        if (items.isEmpty() || notifications.send(new Notification(ownerId, NotificationKind.WORK_DONE, items))) {
            work.rememberDailyEmail(ownerId, now);
        }
    }

    @BackgroundJob("delete-old-work")
    void deleteOld() {
        work.deleteWithoutPlace();
    }
}
