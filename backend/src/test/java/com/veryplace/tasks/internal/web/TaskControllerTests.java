package com.veryplace.tasks.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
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
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

/** {@link com.veryplace.ownership.OwnershipTests} checks that nobody reaches a task of another user. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class TaskControllerTests {

    private static final String ADDRESS = "/api/v1/tasks";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    TestUsers users;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    // Create

    @Test
    void createsATask() throws Exception {
        String id = idOf(create("{\"title\": \"  Pay\\nrent \", \"description\": \" To the bank\\nbefore 5 \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Pay rent"))
                .andExpect(jsonPath("$.description").value("To the bank\nbefore 5"))
                .andExpect(jsonPath("$.tagIds", empty()))
                .andExpect(jsonPath("$.doneAt").value(nullValue()))
                .andExpect(jsonPath("$.createdAt").exists()));

        show(id).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Pay rent"))
                .andExpect(jsonPath("$.description").value("To the bank\nbefore 5"));
    }

    @Test
    void needsOnlyATitle() throws Exception {
        create("{\"title\": \"Pay rent\", \"description\": \"  \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value(nullValue()))
                .andExpect(jsonPath("$.priority").value("NONE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"title\": null}", "{\"title\": \" \\n \"}", "{\"title\": \"\\u0000\"}"})
    void refusesATaskWithoutATitle(String body) throws Exception {
        create(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));
    }

    @Test
    void refusesATaskThatIsTooLong() throws Exception {
        create("{\"title\": \"%s\"}".formatted("a".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));
        create("{\"title\": \"a\", \"description\": \"%s\"}".formatted("a".repeat(5001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"));

        create("{\"title\": \"%s\", \"description\": \"%s\"}".formatted("a".repeat(200), "a".repeat(5000)))
                .andExpect(status().isCreated());
    }

    /** The database cannot save these characters. */
    @Test
    void removesBrokenCharacters() throws Exception {
        create("{\"title\": \"Pay\\u0000 rent\", \"description\": \"To\\u0000 the bank\\ud83d\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Pay rent"))
                .andExpect(jsonPath("$.description").value("To the bank"));
    }

    // List

    @Test
    void showsAnEmptyList() throws Exception {
        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.nextCursor").value(nullValue()));
    }

    @Test
    void showsOpenAndDoneTasksOnTheirOwn() throws Exception {
        String first = createTask("first");
        String second = createTask("second");
        String third = createTask("third");
        String fourth = createTask("fourth");

        finish(third);
        finish(first);

        list("").andExpect(jsonPath("$.items[*].id", contains(fourth, second)));
        list("?view=OPEN").andExpect(jsonPath("$.items[*].id", contains(fourth, second)));
        list("?view=DONE").andExpect(jsonPath("$.items[*].id", contains(first, third)));
    }

    @Test
    void refusesAnUnknownView() throws Exception {
        list("?view=SECRET").andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"OPEN", "DONE"})
    void showsEveryTaskExactlyOnceOnThePages(String view) throws Exception {
        var ids = new ArrayList<String>();

        for (int i = 0; i < 105; i++) {
            ids.add(insertTask("task " + i, view.equals("DONE")));
        }

        String first = textOf(list("?view=" + view));
        String second = textOf(list("?view=" + view + "&cursor=" + JsonPath.read(first, "$.nextCursor")));
        String third = textOf(list("?view=" + view + "&cursor=" + JsonPath.read(second, "$.nextCursor")));

        var shown = new ArrayList<String>();
        List.of(first, second, third).forEach(page -> shown.addAll(JsonPath.read(page, "$.items[*].id")));

        assertThat(shown).containsExactlyInAnyOrderElementsOf(ids);
        assertThat(JsonPath.<Object>read(third, "$.nextCursor")).isNull();
    }

    @Test
    void theTaskOfAnotherUserIsNoCursor() throws Exception {
        String id = createTask("Pay rent");
        TestUser ravi = users.createAndLogIn();
        mvc.perform(json(post(ADDRESS), "{\"title\": \"Call Asha\"}").with(ravi))
                .andExpect(status().isCreated());

        mvc.perform(get(ADDRESS + "?cursor=" + id).with(ravi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()));
    }

    // Change

    @Test
    void changesOnlyWhatTheRequestHas() throws Exception {
        String id = createTask("Pay rent");

        update(id, "{\"description\": \"To the bank\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Pay rent"))
                .andExpect(jsonPath("$.description").value("To the bank"));
        update(id, "{\"title\": \" Pay the rent \"}")
                .andExpect(jsonPath("$.title").value("Pay the rent"))
                .andExpect(jsonPath("$.description").value("To the bank"));

        show(id).andExpect(jsonPath("$.title").value("Pay the rent"))
                .andExpect(jsonPath("$.description").value("To the bank"))
                .andExpect(jsonPath("$.doneAt").value(nullValue()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\" \\n \""})
    void removesTheDescription(String nothing) throws Exception {
        String id = createTask("Pay rent");
        update(id, "{\"description\": \"To the bank\"}");

        update(id, "{\"description\": %s}".formatted(nothing))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value(nullValue()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"\"", "\"  \"", "\"\\u0000\""})
    void refusesAnEmptyTitle(String title) throws Exception {
        String id = createTask("Pay rent");

        update(id, "{\"title\": %s}".formatted(title))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("title"));

        show(id).andExpect(jsonPath("$.title").value("Pay rent"));
    }

    @Test
    void refusesADescriptionThatIsTooLong() throws Exception {
        String id = createTask("Pay rent");

        update(id, "{\"description\": \"%s\"}".formatted("a".repeat(5001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("description"));
    }

    // Done

    @Test
    void finishesAndReopensATask() throws Exception {
        String id = createTask("Pay rent");

        String doneAt = JsonPath.read(textOf(finish(id).andExpect(status().isOk())), "$.doneAt");
        assertThat(doneAt).isNotNull();

        // A second click changes nothing, so the task keeps its place in the list.
        String again = JsonPath.read(textOf(finish(id)), "$.doneAt");
        assertThat(again.substring(0, 20)).isEqualTo(doneAt.substring(0, 20));

        update(id, "{\"done\": false}").andExpect(jsonPath("$.doneAt").value(nullValue()));
        show(id).andExpect(jsonPath("$.doneAt").value(nullValue()));
    }

    // Trash

    @Test
    void aDeletedTaskIsGoneUntilItsOwnerRestoresIt() throws Exception {
        String id = createTask("Pay rent");
        String other = createTask("Call mom");
        finish(id);

        remove(id).andExpect(status().isNoContent());

        assertGone(show(id));
        assertGone(update(id, "{\"title\": \"Goa\"}"));
        assertGone(remove(id));
        list("").andExpect(jsonPath("$.items[*].id", contains(other)));
        list("?view=DONE").andExpect(jsonPath("$.items", empty()));

        restore(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Pay rent"))
                .andExpect(jsonPath("$.doneAt").exists());
        list("?view=DONE").andExpect(jsonPath("$.items[*].id", contains(id)));
    }

    @Test
    void restoringTwoTimesIsFine() throws Exception {
        String id = createTask("Pay rent");
        remove(id);

        restore(id).andExpect(status().isOk());
        restore(id).andExpect(status().isOk());
    }

    /** From then on, the job may delete the task at any moment. */
    @Test
    void nobodyRestoresATaskAfter30Days() throws Exception {
        String id = createTask("Pay rent");
        jdbc.sql("UPDATE tasks SET deleted_at = now() - INTERVAL '30 days 1 minute' WHERE id = ?")
                .param(UUID.fromString(id))
                .update();

        assertGone(restore(id));
    }

    /** Both requests read the task before the other one saves it. A change must not bring the task back. */
    @Test
    void aChangeNeverBringsADeletedTaskBack() throws Exception {
        for (int i = 0; i < 20; i++) {
            String id = createTask("Pay rent");

            var changing = inBackground(json(patch(ADDRESS + "/" + id), "{\"title\": \"Goa\"}"));
            var deleting = inBackground(delete(ADDRESS + "/" + id));

            assertThat(changing.join()).isIn(200, 404);
            assertThat(deleting.join()).isEqualTo(204);
            assertGone(show(id));
        }
    }

    // Limits

    @Test
    void stopsAProgramThatCreatesTooManyTasks() throws Exception {
        useUp(new RateLimit("task-new", 300, Duration.ofHours(1)));

        create("{\"title\": \"Pay rent\"}")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void stopsAProgramThatChangesTooMuch() throws Exception {
        String id = createTask("Pay rent");
        useUp(new RateLimit("task-change", 1800, Duration.ofHours(1)));

        finish(id).andExpect(status().isTooManyRequests());
        restore(id).andExpect(status().isTooManyRequests());

        // Reading and deleting always work.
        show(id).andExpect(status().isOk());
        remove(id).andExpect(status().isNoContent());
    }

    private void useUp(RateLimit limit) {
        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }
    }

    private static void assertGone(ResultActions answer) throws Exception {
        answer.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"));
    }

    private String createTask(String title) throws Exception {
        return idOf(create("{\"title\": \"%s\"}".formatted(title)).andExpect(status().isCreated()));
    }

    /** Faster than a request. All of them have exactly the same times. */
    private String insertTask(String title, boolean done) {
        UUID id = UUID.randomUUID();

        jdbc.sql("""
                INSERT INTO tasks (id, account_id, title, created_at, done_at)
                VALUES (:id, :accountId, :title, date_trunc('day', now()),
                    CASE WHEN :done THEN date_trunc('day', now()) END)
                """)
                .param("id", id)
                .param("accountId", asha.id())
                .param("title", title)
                .param("done", done)
                .update();

        return id.toString();
    }

    private ResultActions create(String body) throws Exception {
        return mvc.perform(json(post(ADDRESS), body).with(asha));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(ADDRESS + query).with(asha));
    }

    private ResultActions show(String id) throws Exception {
        return mvc.perform(get(ADDRESS + "/" + id).with(asha));
    }

    private ResultActions update(String id, String body) throws Exception {
        return mvc.perform(json(patch(ADDRESS + "/" + id), body).with(asha));
    }

    private ResultActions finish(String id) throws Exception {
        return update(id, "{\"done\": true}");
    }

    private ResultActions remove(String id) throws Exception {
        return mvc.perform(delete(ADDRESS + "/" + id).with(asha));
    }

    private ResultActions restore(String id) throws Exception {
        return mvc.perform(post(ADDRESS + "/" + id + "/restore").with(asha));
    }

    private CompletableFuture<Integer> inBackground(MockHttpServletRequestBuilder request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return mvc.perform(request.with(asha)).andReturn().getResponse().getStatus();
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        });
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String idOf(ResultActions answer) throws Exception {
        return JsonPath.read(textOf(answer), "$.id");
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
