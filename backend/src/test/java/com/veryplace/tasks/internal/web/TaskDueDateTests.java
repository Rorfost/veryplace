package com.veryplace.tasks.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The due date and the reminder of a task. {@code ReminderTests} checks the moments of a reminder. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class TaskDueDateTests {

    private static final String ADDRESS = "/api/v1/tasks";
    private static final String KOLKATA = "Asia/Kolkata";

    /** The first and the last time zone of the world. It is never the same day in both. */
    private static final String FIRST_ZONE = "Pacific/Kiritimati";

    private static final String LAST_ZONE = "Etc/GMT+12";

    private static final String DUE = "\"due\": {\"date\": \"2030-06-15\", \"time\": \"10:00\"}";
    private static final String HOUR_BEFORE = "\"reminder\": {\"kind\": \"HOUR_BEFORE\"}";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    TestUser asha;

    @BeforeEach
    void createUserInIndia() throws Exception {
        asha = users.createAndLogIn();
        moveTo(KOLKATA);
    }

    // Due date

    @Test
    void savesADayWithOrWithoutATime() throws Exception {
        String id = create("\"due\": {\"date\": \"2030-06-15\"}");
        show(id).andExpect(jsonPath("$.due.date").value("2030-06-15"))
                .andExpect(jsonPath("$.due.time").value(nullValue()))
                .andExpect(jsonPath("$.reminder").value(nullValue()));

        update(id, "\"due\": {\"date\": \"2030-06-16\", \"time\": \"08:05\"}").andExpect(status().isOk());
        show(id).andExpect(jsonPath("$.due.date").value("2030-06-16"))
                .andExpect(jsonPath("$.due.time").value("08:05"));

        // Another change leaves it there.
        update(id, "\"title\": \"Pay the rent\"")
                .andExpect(jsonPath("$.due.time").value("08:05"));
        update(id, "\"due\": null").andExpect(jsonPath("$.due").value(nullValue()));
        show(id).andExpect(jsonPath("$.due").value(nullValue()));
    }

    /** Midnight and the last minute of a day must not move to another day. */
    @ParameterizedTest
    @ValueSource(strings = {"00:00", "23:59"})
    void savesExactlyWhatTheUserChose(String time) throws Exception {
        String id = create("\"due\": {\"date\": \"2030-06-15\", \"time\": \"%s\"}".formatted(time));

        String saved = jdbc.sql("SELECT due_on || ' ' || to_char(due_time, 'HH24:MI:SS') FROM tasks WHERE id = ?")
                .param(UUID.fromString(id))
                .query(String.class)
                .single();

        assertThat(saved).isEqualTo("2030-06-15 " + time + ":00");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"time\": \"10:00\"}",
                "{\"date\": \"2030-02-30\"}",
                "{\"date\": \"tomorrow\"}",
                "{\"date\": \"1999-12-31\"}",
                "{\"date\": \"3000-01-01\"}",
                "{\"date\": \"+999999999-01-01\"}",
                "{\"date\": \"2030-06-15\", \"time\": \"25:00\"}",
                "{\"date\": \"2030-06-15\", \"time\": \"24:00\"}"
            })
    void refusesAnImpossibleDate(String due) throws Exception {
        String id = create("\"due\": {\"date\": \"2030-06-15\"}");

        update(id, "\"due\": " + due).andExpect(status().isBadRequest());

        show(id).andExpect(jsonPath("$.due.date").value("2030-06-15"));
    }

    // Reminder

    @Test
    void aReminderFollowsTheDueDate() throws Exception {
        String id = create(DUE + ", " + HOUR_BEFORE);
        show(id).andExpect(jsonPath("$.reminder.kind").value("HOUR_BEFORE"))
                .andExpect(jsonPath("$.reminder.at").value(nullValue()))
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-15T03:30:00Z"));

        update(id, "\"due\": {\"date\": \"2030-06-20\", \"time\": \"10:00\"}")
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-20T03:30:00Z"));

        update(id, "\"reminder\": {\"kind\": \"DAY_BEFORE\"}")
                .andExpect(jsonPath("$.due.date").value("2030-06-20"))
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-19T04:30:00Z"));

        update(id, "\"reminder\": {\"kind\": \"AT_DUE_TIME\"}")
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-20T04:30:00Z"));

        update(id, "\"reminder\": null")
                .andExpect(jsonPath("$.reminder").value(nullValue()))
                .andExpect(jsonPath("$.due.date").value("2030-06-20"));
    }

    @Test
    void aReminderGoesAwayWithItsDueDate() throws Exception {
        String id = create(DUE + ", " + HOUR_BEFORE);

        update(id, "\"due\": null")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reminder").value(nullValue()));
    }

    @Test
    void aCustomReminderNeedsNoDueDate() throws Exception {
        String id = create("\"reminder\": {\"kind\": \"CUSTOM\", \"at\": \"2030-06-01T18:15\"}");
        show(id).andExpect(jsonPath("$.reminder.at").value("2030-06-01T18:15"))
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-01T12:45:00Z"));

        update(id, DUE).andExpect(jsonPath("$.reminder.comesAt").value("2030-06-01T12:45:00Z"));
        update(id, "\"due\": null").andExpect(jsonPath("$.reminder.comesAt").value("2030-06-01T12:45:00Z"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"{\"kind\": \"DAY_BEFORE\"}", "{\"kind\": \"CUSTOM\"}", "{\"kind\": \"CUSTOM\", \"at\": null}"})
    void refusesAReminderWithoutATime(String reminder) throws Exception {
        String id = create("\"description\": \"To the bank\"");

        update(id, "\"reminder\": " + reminder)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REMINDER"));
        send(post(ADDRESS), "{\"title\": \"Pay rent\", \"reminder\": %s}".formatted(reminder))
                .andExpect(status().isBadRequest());

        show(id).andExpect(jsonPath("$.reminder").value(nullValue()));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"kind\": \"WEEK_BEFORE\"}",
                "{\"kind\": \"CUSTOM\", \"at\": \"9999-06-01T18:15\"}",
                "{\"kind\": \"CUSTOM\", \"at\": \"2030-02-30T18:15\"}",
                "{\"kind\": \"CUSTOM\", \"at\": \"2030-06-01T24:00\"}",
                "{\"kind\": \"CUSTOM\", \"at\": \"soon\"}"
            })
    void refusesAnUnknownReminder(String reminder) throws Exception {
        String id = create(DUE);

        update(id, "\"reminder\": " + reminder).andExpect(status().isBadRequest());
    }

    /** Otherwise the user would get an email right after saving. */
    @Test
    void aReminderFromThePastNeverComes() throws Exception {
        String id = create("\"due\": {\"date\": \"2020-06-15\"}, " + HOUR_BEFORE);

        show(id).andExpect(jsonPath("$.reminder.kind").value("HOUR_BEFORE"))
                .andExpect(jsonPath("$.reminder.comesAt").value(nullValue()));
    }

    @Test
    void aMissedReminderDoesNotComeLater() throws Exception {
        String reopened = create(DUE + ", " + HOUR_BEFORE);
        update(reopened, "\"done\": true")
                .andExpect(jsonPath("$.reminder.comesAt").value(notNullValue()));
        letReminderPass(reopened);
        update(reopened, "\"done\": false")
                .andExpect(jsonPath("$.reminder.comesAt").value(nullValue()));

        String restored = create(DUE + ", " + HOUR_BEFORE);
        mvc.perform(delete(ADDRESS + "/" + restored).with(asha));
        letReminderPass(restored);
        mvc.perform(post(ADDRESS + "/" + restored + "/restore").with(asha))
                .andExpect(jsonPath("$.reminder.comesAt").value(nullValue()));
    }

    @Test
    void aReopenedTaskKeepsAReminderThatIsStillComing() throws Exception {
        String id = create(DUE + ", " + HOUR_BEFORE);

        update(id, "\"done\": true");
        update(id, "\"done\": false").andExpect(jsonPath("$.reminder.comesAt").value("2030-06-15T03:30:00Z"));

        mvc.perform(delete(ADDRESS + "/" + id).with(asha));
        mvc.perform(post(ADDRESS + "/" + id + "/restore").with(asha))
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-15T03:30:00Z"));
    }

    // Time zone

    @Test
    void remindersMoveWithTheUser() throws Exception {
        String open = create(DUE + ", " + HOUR_BEFORE);
        String done = create(DUE + ", " + HOUR_BEFORE);
        update(done, "\"done\": true");
        String deleted = create(DUE + ", " + HOUR_BEFORE);
        mvc.perform(delete(ADDRESS + "/" + deleted).with(asha));
        String sent = create(DUE + ", " + HOUR_BEFORE);
        jdbc.sql("UPDATE tasks SET remind_at = NULL WHERE id = ?")
                .param(UUID.fromString(sent))
                .update();

        TestUser ravi = users.createAndLogIn();
        String foreign = JsonPath.read(
                textOf(mvc.perform(json(post(ADDRESS), "{\"title\": \"Call\", %s, %s}".formatted(DUE, HOUR_BEFORE))
                        .with(ravi))),
                "$.id");

        moveTo("Europe/Berlin");

        show(open)
                .andExpect(jsonPath("$.due.time").value("10:00"))
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-15T07:00:00Z"));
        show(done).andExpect(jsonPath("$.reminder.comesAt").value("2030-06-15T07:00:00Z"));
        show(sent).andExpect(jsonPath("$.reminder.comesAt").value(nullValue()));
        mvc.perform(post(ADDRESS + "/" + deleted + "/restore").with(asha))
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-15T07:00:00Z"));

        // The other user has no time zone yet, so the reminder uses UTC.
        mvc.perform(get(ADDRESS + "/" + foreign).with(ravi))
                .andExpect(jsonPath("$.reminder.comesAt").value("2030-06-15T09:00:00Z"));
    }

    @Test
    void todayIsTheDayOfTheUser() throws Exception {
        moveTo(FIRST_ZONE);
        LocalDate today = LocalDate.now(ZoneId.of(FIRST_ZONE));
        String id = createDueOn(today);

        list("?view=TODAY").andExpect(jsonPath("$.items[*].id", contains(id)));

        moveTo(LAST_ZONE);

        list("?view=TODAY").andExpect(jsonPath("$.items", empty()));
        list("?view=UPCOMING").andExpect(jsonPath("$.items[*].id", contains(id)));
    }

    // List

    @Test
    void eachViewHasItsOwnTasks() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of(KOLKATA));
        String upcoming = createDueOn(today.plusDays(1));
        String overdue = createDueOn(today.minusDays(1));
        String noDate = create("\"priority\": \"HIGH\"");
        String now = createDueOn(today);
        String done = createDueOn(today);
        update(done, "\"done\": true");

        list("").andExpect(jsonPath("$.items[*].id", contains(overdue, now, upcoming, noDate)));
        list("?view=OVERDUE").andExpect(jsonPath("$.items[*].id", contains(overdue)));
        list("?view=TODAY").andExpect(jsonPath("$.items[*].id", contains(now)));
        list("?view=UPCOMING").andExpect(jsonPath("$.items[*].id", contains(upcoming)));
        list("?view=NO_DATE").andExpect(jsonPath("$.items[*].id", contains(noDate)));
        list("?view=DONE").andExpect(jsonPath("$.items[*].id", contains(done)));
    }

    @Test
    void sortsByDateThenTimeThenPriority() throws Exception {
        String allDay = create("\"due\": {\"date\": \"2030-06-15\"}");
        String allDayHigh = create("\"due\": {\"date\": \"2030-06-15\"}, \"priority\": \"HIGH\"");
        String evening = create("\"due\": {\"date\": \"2030-06-15\", \"time\": \"23:59\"}");
        String morning = create("\"due\": {\"date\": \"2030-06-15\", \"time\": \"08:00\"}");
        String dayBefore = create("\"due\": {\"date\": \"2030-06-14\"}");

        list("").andExpect(jsonPath("$.items[*].id", contains(dayBefore, morning, evening, allDayHigh, allDay)));
        list("?sort=PRIORITY")
                .andExpect(jsonPath("$.items[*].id", contains(allDayHigh, dayBefore, morning, evening, allDay)));
        list("?sort=NEWEST")
                .andExpect(jsonPath("$.items[*].id", contains(dayBefore, morning, evening, allDayHigh, allDay)));
    }

    /** The pages must not lose a task at the border between two days, or between a day and no date. */
    @ParameterizedTest
    @CsvSource({"DUE_DATE", "PRIORITY"})
    void showsEveryTaskExactlyOnceOnThePages(String sort) throws Exception {
        jdbc.sql("""
                INSERT INTO tasks (id, account_id, title, due_on, due_time, created_at)
                SELECT gen_random_uuid(), ?, 'task ' || i,
                    CASE WHEN i % 3 > 0 THEN DATE '2030-06-15' + i % 2 END,
                    CASE WHEN i % 3 = 1 THEN TIME '10:00' END,
                    date_trunc('day', now())
                FROM generate_series(1, 105) i
                """).param(asha.id()).update();

        String first = textOf(list("?sort=" + sort));
        String second = textOf(list("?sort=" + sort + "&cursor=" + JsonPath.read(first, "$.nextCursor")));
        String third = textOf(list("?sort=" + sort + "&cursor=" + JsonPath.read(second, "$.nextCursor")));

        var titles = new ArrayList<String>();
        List.of(first, second, third).forEach(page -> titles.addAll(JsonPath.read(page, "$.items[*].title")));

        assertThat(titles).hasSize(105).doesNotHaveDuplicates();
        assertThat(JsonPath.<Object>read(third, "$.nextCursor")).isNull();
    }

    /** As if the moment of the reminder were over. */
    private void letReminderPass(String id) {
        jdbc.sql("UPDATE tasks SET remind_at = now() - INTERVAL '1 minute' WHERE id = ?")
                .param(UUID.fromString(id))
                .update();
    }

    private void moveTo(String timeZone) throws Exception {
        send(patch("/api/v1/accounts/me/settings"), "{\"timeZone\": \"%s\"}".formatted(timeZone))
                .andExpect(status().isOk());
    }

    private String createDueOn(LocalDate day) throws Exception {
        return create("\"due\": {\"date\": \"%s\"}".formatted(day));
    }

    /** @param fields more fields for the request, without the title */
    private String create(String fields) throws Exception {
        ResultActions answer = send(post(ADDRESS), "{\"title\": \"Pay rent\", %s}".formatted(fields))
                .andExpect(status().isCreated());

        return JsonPath.read(textOf(answer), "$.id");
    }

    private ResultActions update(String id, String fields) throws Exception {
        return send(patch(ADDRESS + "/" + id), "{" + fields + "}");
    }

    private ResultActions show(String id) throws Exception {
        return mvc.perform(get(ADDRESS + "/" + id).with(asha));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(ADDRESS + query).with(asha));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(json(request, body).with(asha));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
