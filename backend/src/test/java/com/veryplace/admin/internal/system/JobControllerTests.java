package com.veryplace.admin.internal.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestAdmin.class})
@SpringBootTest
@AutoConfigureMockMvc
class JobControllerTests {

    private static final String JOBS = "/api/v1/admin/jobs";
    private static final String HISTORY = "/api/v1/admin/actions?group=CHANGES";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestAdmin admins;

    TestUser admin;

    @BeforeEach
    void openArea() throws Exception {
        jdbc.sql("DELETE FROM admin_actions").update();
        jdbc.sql("DELETE FROM job_runs").update();
        jdbc.sql("DELETE FROM event_publication").update();
        jdbc.sql("DELETE FROM given_up_events").update();

        admin = admins.createAndOpenArea();
    }

    @Test
    void startsAJobAndRemembersWhoDidIt() throws Exception {
        start("delete-old-feedback").andExpect(status().isAccepted());

        await().untilAsserted(() ->
                showJobs().andExpect(jsonPath("$.jobs[?(@.name == 'delete-old-feedback')].status", hasItem("WORKED"))));

        mvc.perform(get(HISTORY).with(admin))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].kind").value("JOB_STARTED"))
                .andExpect(jsonPath("$.items[0].job").value("delete-old-feedback"))
                .andExpect(jsonPath("$.items[0].admin.id").value(admin.id().toString()))
                .andExpect(jsonPath("$.items[0].user").isEmpty());
    }

    @Test
    void theJobReallyDoesItsWork() throws Exception {
        jdbc.sql("""
                        INSERT INTO feedback (id, account_id, kind, message, status, created_at)
                        VALUES (uuidv7(), uuidv4(), 'IDEA', 'Too old', 'NEW', now() - INTERVAL '366 days')
                        """).update();

        start("delete-old-feedback").andExpect(status().isAccepted());

        await().untilAsserted(() -> assertThat(jdbc.sql("SELECT count(*) FROM feedback WHERE message = 'Too old'")
                        .query(Integer.class)
                        .single())
                .isZero());
    }

    @Test
    void refusesAnUnknownJob() throws Exception {
        start("delete-everything")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("JOB_NOT_FOUND"));

        mvc.perform(get(HISTORY).with(admin)).andExpect(jsonPath("$.items", empty()));
    }

    /** The email address is in the event, but the admin must never see it here. */
    @Test
    void showsOnlyTheKindOfAFailedEmail() throws Exception {
        insertFailedEvent("com.veryplace.account.internal.passwordreset.PasswordResetRequested");
        insertFailedEvent("com.veryplace.account.internal.passwordreset.PasswordResetRequested");
        insertFailedEvent("com.veryplace.Outer$Nested");
        jdbc.sql("INSERT INTO given_up_events (id, kind) VALUES (uuidv4(), 'EmailChanged')")
                .update();

        showJobs()
                .andExpect(jsonPath("$.waitingEvents", hasSize(2)))
                .andExpect(jsonPath("$.waitingEvents[?(@.kind == 'PasswordResetRequested')].events", hasItem(2)))
                .andExpect(jsonPath("$.waitingEvents[*].kind", hasItem("Nested")))
                .andExpect(jsonPath("$.givenUpEvents", hasSize(1)))
                .andExpect(jsonPath("$.givenUpEvents[0].kind").value("EmailChanged"))
                .andExpect(jsonPath("$.givenUpEvents[0].events").value(1))
                .andExpect(content().string(not(containsString("asha@example.com"))));
    }

    @Test
    void remembersWhoTriedTheEmailsAgain() throws Exception {
        mvc.perform(post("/api/v1/admin/failed-events/tries").with(admin)).andExpect(status().isAccepted());

        mvc.perform(get(HISTORY).with(admin))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].kind").value("FAILED_EVENTS_TRIED"))
                .andExpect(jsonPath("$.items[0].job").isEmpty());
    }

    private ResultActions showJobs() throws Exception {
        return mvc.perform(get(JOBS).with(admin)).andExpect(status().isOk());
    }

    private ResultActions start(String job) throws Exception {
        return mvc.perform(post(JOBS + "/{name}/runs", job).with(admin));
    }

    private void insertFailedEvent(String type) {
        jdbc.sql("""
                        INSERT INTO event_publication (
                            id, listener_id, event_type, serialized_event, publication_date, status, completion_attempts
                        ) VALUES (uuidv4(), 'test', ?, '{"email": "asha@example.com"}', now(), 'FAILED', 1)
                        """).param(type).update();
    }
}
