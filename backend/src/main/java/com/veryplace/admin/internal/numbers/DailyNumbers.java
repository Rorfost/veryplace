package com.veryplace.admin.internal.numbers;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.veryplace.account.AccountStatistics;
import com.veryplace.bookmarks.BookmarkStatistics;
import com.veryplace.collections.CollectionStatistics;
import com.veryplace.common.BackgroundJob;
import com.veryplace.feedback.FeedbackStatistics;
import com.veryplace.files.FileNumbers;
import com.veryplace.files.FileStatistics;
import com.veryplace.notes.NoteStatistics;
import com.veryplace.sharing.SharingStatistics;
import com.veryplace.tasks.TaskStatistics;
import com.veryplace.visits.VisitStatistics;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Remembers the totals of each day. The app deletes old things all the time, so nobody could count them later.
 *
 * <p>Our days are in UTC, because one saved total cannot fit the days of every time zone.
 */
@Service
@RequiredArgsConstructor
public class DailyNumbers {

    /** We know the traffic only for the last 30 days, together with today. */
    private static final int DAYS_WE_CAN_COUNT = 30;

    private static final int DAYS_TO_COME_BACK = 7;

    private final DailyNumbersRepository repository;
    private final AccountStatistics accounts;
    private final SharingStatistics sharing;
    private final FileStatistics files;
    private final CollectionStatistics collections;
    private final NoteStatistics notes;
    private final TaskStatistics tasks;
    private final BookmarkStatistics bookmarks;
    private final VisitStatistics visits;
    private final FeedbackStatistics feedback;

    /** Saves every day that ended, also the days when the backend was off. */
    @BackgroundJob("save-daily-numbers")
    public void saveMissingDays() {
        LocalDate today = today();
        LocalDate yesterday = today.minusDays(1);
        LocalDate firstDay = today.minusDays(DAYS_WE_CAN_COUNT - 1);
        Map<LocalDate, DayNumbersResponse> saved = findSaved(firstDay);

        firstDay.datesUntil(today)
                .filter(day -> !saved.containsKey(day))
                .map(day -> day.equals(yesterday) ? countWithSpace(day) : count(day, null, null))
                .forEach(repository::save);

        saved.values().forEach(this::addWhoStayed);
    }

    private void addWhoStayed(DayNumbersResponse saved) {
        LocalDate day = saved.day();
        Long startedUsers = saved.startedUsers() == null ? countStarted(day) : saved.startedUsers();
        Long returnedUsers = saved.returnedUsers() == null ? countReturned(day) : saved.returnedUsers();

        if (!Objects.equals(startedUsers, saved.startedUsers())
                || !Objects.equals(returnedUsers, saved.returnedUsers())) {
            repository.saveWhoStayed(day, startedUsers, returnedUsers);
        }
    }

    /** Empty until the first 24 hours of the last new user of this day are over. */
    private Long countStarted(LocalDate day) {
        return day.plusDays(1).isBefore(today()) ? accounts.countUsersWhoStarted(day) : null;
    }

    /** Empty until the next 7 days are over. */
    private Long countReturned(LocalDate day) {
        return day.plusDays(DAYS_TO_COME_BACK).isBefore(today()) ? accounts.countUsersWhoCameBack(day) : null;
    }

    /** @param days how many, together with today */
    DailyNumbersResponse findLast(int days) {
        LocalDate today = today();
        LocalDate firstDay = today.minusDays(days - 1);
        Map<LocalDate, DayNumbersResponse> saved = findSaved(firstDay);

        List<DayNumbersResponse> everyDay = firstDay.datesUntil(today.plusDays(1))
                .map(day -> day.equals(today)
                        ? countWithSpace(today)
                        : saved.getOrDefault(day, DayNumbersResponse.unknown(day)))
                .toList();

        return new DailyNumbersResponse(everyDay, visits.findParts(firstDay), feedback.countHandled(startOf(firstDay)));
    }

    private Map<LocalDate, DayNumbersResponse> findSaved(LocalDate firstDay) {
        return repository.findSince(firstDay).stream().collect(toMap(DayNumbersResponse::day, identity()));
    }

    /** The space is always the space of right now, so this fits only today, and yesterday until we saved it. */
    private DayNumbersResponse countWithSpace(LocalDate day) {
        FileNumbers now = files.count();

        return count(day, now.storage().usedBytes(), now.database().usedBytes());
    }

    private DayNumbersResponse count(LocalDate day, Long storageBytes, Long databaseBytes) {
        Instant from = startOf(day);
        Instant to = startOf(day.plusDays(1));

        return new DayNumbersResponse(
                day,
                accounts.countNew(from, to),
                countStarted(day),
                countReturned(day),
                sharing.countNewItems(from, to),
                sharing.countOpens(from, to),
                files.countTraffic(day),
                storageBytes,
                databaseBytes,
                visits.countOn(day),
                accounts.countActiveOn(day),
                collections.countNew(from, to),
                notes.countNew(from, to),
                files.countNew(from, to),
                tasks.countNew(from, to),
                bookmarks.countNew(from, to));
    }

    private static Instant startOf(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private static LocalDate today() {
        return LocalDate.now(ZoneOffset.UTC);
    }
}
