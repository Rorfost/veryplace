package com.veryplace.admin.internal.numbers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.AppTest;
import com.veryplace.account.TestUser;
import com.veryplace.admin.TestAdmin;
import com.veryplace.feedback.HandledReports;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@AppTest
class DailyNumbersTests {

    private static final String ADDRESS = "/api/v1/admin/daily-numbers";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestAdmin admins;

    @Autowired
    DailyNumbers numbers;

    final LocalDate today = LocalDate.now(ZoneOffset.UTC);

    @BeforeEach
    void startFresh() {
        // Other tests leave rows from many days.
        jdbc.sql(
                        "TRUNCATE daily_numbers, visits, active_users, accounts, shared_items, file_traffic, notes, report_cases CASCADE")
                .update();
    }

    @Test
    void countsWhatHappenedOnEachDay() {
        LocalDate day = today.minusDays(3);
        insertUser(day + "T00:00:00Z", day + "T00:00:00Z");
        insertUser(day + "T23:59:59Z", day + "T23:59:59Z");
        insertUser(day.plusDays(1) + "T00:00:00Z", day.plusDays(1) + "T00:00:00Z");
        UUID item = insertItem(day + "T12:00:00Z");
        insertOpens(item, day + "T00:00:00Z", 4);
        insertOpens(item, day + "T23:45:00Z", 3);
        insertOpens(item, day.plusDays(1) + "T00:00:00Z", 100);
        insertTraffic(day, 7);
        insertTraffic(day, 5);
        insertTraffic(day.minusDays(1), 100);
        insertVisits(day, "HOME", 4);
        insertVisits(day, "APP", 2);
        jdbc.sql("INSERT INTO active_users VALUES (?, 1)").param(day).update();

        numbers.saveMissingDays();

        assertThat(find(day))
                .usingRecursiveComparison()
                .ignoringExpectedNullFields()
                .isEqualTo(
                        new DayNumbersResponse(day, 2L, 0L, null, 1L, 7L, 12L, null, null, 6L, 1L, 0L, 0L, 0L, 0L, 0L));
    }

    /** Somebody who signed up in the evening may confirm the email after midnight. */
    @Test
    void aUserIsNewOnTheDayOfTheConfirmation() {
        LocalDate day = today.minusDays(3);
        insertUser(day.minusDays(1) + "T23:00:00Z", day + "T01:00:00Z");
        insertUser(day + "T10:00:00Z", null);

        numbers.saveMissingDays();

        assertThat(find(day).newUsers()).isOne();
        assertThat(find(day.minusDays(1)).newUsers()).isZero();
    }

    /** A new email address has to be confirmed too, and this can happen after years. */
    @Test
    void anEmailChangeDoesNotMakeANewUser() {
        LocalDate day = today.minusDays(3);
        insertUser(day.minusDays(100) + "T10:00:00Z", day + "T10:00:00Z");

        numbers.saveMissingDays();

        assertThat(find(day).newUsers()).isZero();
    }

    @Test
    void countsTheNewUsersWhoSaveOrShareSomethingOnTheirFirstDay() {
        LocalDate day = today.minusDays(3);
        String confirmedAt = day + "T10:00:00Z";
        UUID wrote = insertUser(confirmedAt, confirmedAt);
        insertNote(wrote, day + "T10:05:00Z");
        insertItem(wrote, day.plusDays(1) + "T09:59:59Z");
        // Shared without an account, and kept after the sign-up.
        insertItem(insertUser(confirmedAt, confirmedAt), day.minusDays(2) + "T10:00:00Z");
        insertNote(insertUser(confirmedAt, confirmedAt), day.plusDays(1) + "T10:00:00Z");
        insertUser(confirmedAt, confirmedAt);

        numbers.saveMissingDays();

        assertThat(find(day).newUsers()).isEqualTo(4);
        assertThat(find(day).startedUsers()).isEqualTo(2);
    }

    @Test
    void countsTheNewUsersWhoComeBackInTheNextWeek() {
        LocalDate day = today.minusDays(8);
        String confirmedAt = day + "T10:00:00Z";
        setLastActiveDay(insertUser(confirmedAt, confirmedAt), day.plusDays(1));
        setLastActiveDay(insertUser(confirmedAt, confirmedAt), day.plusDays(7));
        setLastActiveDay(insertUser(confirmedAt, confirmedAt), day);
        insertUser(confirmedAt, confirmedAt);

        numbers.saveMissingDays();

        assertThat(find(day).returnedUsers()).isEqualTo(2);
    }

    /** The other numbers of a day are saved in the next night, but users need time to start and to come back. */
    @Test
    void addsTheNumbersThatNeedMoreTimeLater() {
        LocalDate day = today.minusDays(8);
        numbers.saveMissingDays();
        assertThat(find(today.minusDays(1)).startedUsers()).isNull();
        assertThat(find(today.minusDays(2)).startedUsers()).isZero();
        assertThat(find(day.plusDays(1)).returnedUsers()).isNull();

        // As if only the first numbers were known until now.
        jdbc.sql("UPDATE daily_numbers SET new_users = 42, started_users = 7, returned_users = NULL WHERE day = ?")
                .param(day)
                .update();
        setLastActiveDay(insertUser(day + "T10:00:00Z", day + "T10:00:00Z"), day.plusDays(3));

        numbers.saveMissingDays();

        assertThat(find(day).newUsers()).isEqualTo(42);
        assertThat(find(day).startedUsers()).isEqualTo(7);
        assertThat(find(day).returnedUsers()).isOne();
    }

    @Test
    void showsHowFastWeDecideAboutReports() {
        assertThat(numbers.findLast(30).reports()).isEqualTo(new HandledReports(0, null));

        UUID first = insertCase();
        insertReport(first, 600);
        insertReport(first, 500);
        insertDecision(first, "NOTHING_WRONG", 590);
        // Answers only the second report.
        insertDecision(first, "TURNED_OFF", 440);
        // Corrects a mistake, and nobody reported it again.
        insertDecision(first, "TURNED_ON", 100);

        UUID gone = insertCase();
        insertReport(gone, 600);
        insertDecision(gone, "ITEM_GONE", 10);

        UUID old = insertCase();
        insertReport(old, 60 * 24 * 50);
        insertDecision(old, "NOTHING_WRONG", 60 * 24 * 40);

        // One took 10 minutes, and the other one 60.
        assertThat(numbers.findLast(30).reports()).isEqualTo(new HandledReports(2, 35L));
        assertThat(numbers.findLast(90).reports().decisions()).isEqualTo(3);
    }

    @Test
    void savesEveryMissingDayAndLeavesTheOthers() {
        LocalDate saved = today.minusDays(5);
        numbers.saveMissingDays();
        jdbc.sql("DELETE FROM daily_numbers WHERE day <> ?").param(saved).update();
        jdbc.sql("UPDATE daily_numbers SET new_users = 42").update();

        numbers.saveMissingDays();

        assertThat(jdbc.sql("SELECT day FROM daily_numbers ORDER BY day")
                        .query(LocalDate.class)
                        .list())
                .isEqualTo(today.minusDays(29).datesUntil(today).toList());
        assertThat(find(saved).newUsers()).isEqualTo(42);
    }

    /** Nobody can find out later how large something was. */
    @Test
    void knowsTheSpaceOnlyOfYesterday() {
        numbers.saveMissingDays();

        assertThat(find(today.minusDays(1)).storageBytes()).isNotNull();
        assertThat(find(today.minusDays(1)).databaseBytes()).isPositive();
        assertThat(find(today.minusDays(2)).storageBytes()).isNull();
        assertThat(find(today.minusDays(2)).databaseBytes()).isNull();
    }

    @Test
    void todayIsCountedNow() {
        insertItem(today + "T00:00:00Z");

        DayNumbersResponse last = numbers.findLast(1).days().getLast();

        assertThat(last.day()).isEqualTo(today);
        assertThat(last.newItems()).isOne();
        assertThat(last.databaseBytes()).isPositive();
        assertThat(jdbc.sql("SELECT count(*) FROM daily_numbers")
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    @Test
    void theAnswerHasEveryDay() throws Exception {
        LocalDate day = today.minusDays(40);
        jdbc.sql("INSERT INTO daily_numbers VALUES (?, 1, 2, 3, 4, 5, 6)")
                .param(day)
                .update();

        List<DayNumbersResponse> days = numbers.findLast(90).days();

        assertThat(days)
                .extracting(DayNumbersResponse::day)
                .isEqualTo(today.minusDays(89).datesUntil(today.plusDays(1)).toList());
        assertThat(days)
                .contains(new DayNumbersResponse(
                        day, 1L, null, null, 2L, 3L, 4L, 5L, 6L, null, null, null, null, null, null, null));
        assertThat(days).contains(DayNumbersResponse.unknown(day.minusDays(1)));

        TestUser admin = admins.createAndOpenArea();
        mvc.perform(get(ADDRESS).with(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.days", hasSize(30)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 366})
    void refusesAStrangePeriod(int days) throws Exception {
        TestUser admin = admins.createAndOpenArea();

        mvc.perform(get(ADDRESS).with(admin).param("days", String.valueOf(days)))
                .andExpect(status().isBadRequest());
    }

    private void insertVisits(LocalDate day, String area, int count) {
        jdbc.sql("INSERT INTO visits VALUES (?, ?, 'PHONE', 'DIRECT', ?)")
                .params(day, area, count)
                .update();
    }

    private DayNumbersResponse find(LocalDate day) {
        return numbers.findLast(30).days().stream()
                .filter(found -> found.day().equals(day))
                .findFirst()
                .orElseThrow();
    }

    private UUID insertUser(String createdAt, String confirmedAt) {
        return jdbc.sql("""
                        INSERT INTO accounts (email, name, created_at, email_verified_at)
                        VALUES (?, 'Test user', ?::timestamptz, ?::timestamptz)
                        RETURNING id
                        """)
                .params(UUID.randomUUID() + "@example.com", createdAt, confirmedAt)
                .query(UUID.class)
                .single();
    }

    private void setLastActiveDay(UUID accountId, LocalDate day) {
        jdbc.sql("UPDATE accounts SET last_active_on = ? WHERE id = ?")
                .params(day, accountId)
                .update();
    }

    private void insertNote(UUID accountId, String createdAt) {
        jdbc.sql("INSERT INTO notes (account_id, content, text, created_at) VALUES (?, '{}', 'Goa', ?::timestamptz)")
                .params(accountId, createdAt)
                .update();
    }

    private UUID insertItem(String createdAt) {
        return insertItem(UUID.randomUUID(), createdAt);
    }

    private UUID insertItem(UUID accountId, String createdAt) {
        return jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code, created_at)
                        VALUES (?, 'LINK', left(translate(md5(random()::text), '01ae', 'ghjk'), 22), ?::timestamptz)
                        RETURNING id
                        """).params(accountId, createdAt).query(UUID.class).single();
    }

    private void insertOpens(UUID itemId, String startsAt, int opens) {
        jdbc.sql("""
                        INSERT INTO open_counts (shared_item_id, starts_at, website, device, opens)
                        VALUES (?, ?::timestamptz, '', 'PHONE', ?)
                        """).params(itemId, startsAt, opens).update();
    }

    private UUID insertCase() {
        return jdbc.sql("""
                        INSERT INTO report_cases (id, shared_item_id, item_kind, link, status, last_report_at)
                        VALUES (uuidv4(), uuidv4(), 'LINK', '/s/abc', 'NEW', now())
                        RETURNING id
                        """).query(UUID.class).single();
    }

    private void insertReport(UUID caseId, int minutesAgo) {
        jdbc.sql("""
                        INSERT INTO content_reports (id, case_id, link, reason, created_at)
                        VALUES (uuidv4(), ?, '/s/abc', 'SPAM', now() - make_interval(mins => ?))
                        """).params(caseId, minutesAgo).update();
    }

    private void insertDecision(UUID caseId, String decision, int minutesAgo) {
        jdbc.sql("""
                        INSERT INTO report_decisions (id, case_id, decision, block_reason, admin_id, created_at)
                        VALUES (uuidv4(), ?, ?, ?, uuidv4(), now() - make_interval(mins => ?))
                        """)
                .params(caseId, decision, decision.equals("TURNED_OFF") ? "SPAM" : null, minutesAgo)
                .update();
    }

    private void insertTraffic(LocalDate day, int bytes) {
        jdbc.sql("INSERT INTO file_traffic (day, account_id, used_by, bytes) VALUES (?, uuidv4(), 'OWNER', ?)")
                .params(day, bytes)
                .update();
    }
}
