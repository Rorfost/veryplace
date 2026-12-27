package com.veryplace.admin.internal.numbers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestAdmin.class})
@SpringBootTest
@AutoConfigureMockMvc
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
        jdbc.sql("TRUNCATE daily_numbers, accounts, shared_items, file_traffic CASCADE")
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

        numbers.saveMissingDays();

        assertThat(find(day)).isEqualTo(new DayNumbersResponse(day, 2L, 1L, 7L, 12L, null, null));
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
        assertThat(days).contains(new DayNumbersResponse(day, 1L, 2L, 3L, 4L, 5L, 6L));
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

    private DayNumbersResponse find(LocalDate day) {
        return numbers.findLast(30).days().stream()
                .filter(found -> found.day().equals(day))
                .findFirst()
                .orElseThrow();
    }

    private void insertUser(String createdAt, String confirmedAt) {
        jdbc.sql("""
                        INSERT INTO accounts (email, name, created_at, email_verified_at)
                        VALUES (?, 'Test user', ?::timestamptz, ?::timestamptz)
                        """)
                .params(UUID.randomUUID() + "@example.com", createdAt, confirmedAt)
                .update();
    }

    private UUID insertItem(String createdAt) {
        return jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code, created_at)
                        VALUES (uuidv4(), 'LINK', left(translate(md5(random()::text), '01ae', 'ghjk'), 22), ?::timestamptz)
                        RETURNING id
                        """).param(createdAt).query(UUID.class).single();
    }

    private void insertOpens(UUID itemId, String startsAt, int opens) {
        jdbc.sql("""
                        INSERT INTO open_counts (shared_item_id, starts_at, website, device, opens)
                        VALUES (?, ?::timestamptz, '', 'PHONE', ?)
                        """).params(itemId, startsAt, opens).update();
    }

    private void insertTraffic(LocalDate day, int bytes) {
        jdbc.sql("INSERT INTO file_traffic (day, account_id, used_by, bytes) VALUES (?, uuidv4(), 'OWNER', ?)")
                .params(day, bytes)
                .update();
    }
}
