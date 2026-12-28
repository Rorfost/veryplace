package com.veryplace.tasks.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.email.EmailMessage;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
import org.springframework.jdbc.core.simple.JdbcClient;

/** The job that sends reminders. {@code TaskDueDateTests} checks which moment a reminder has. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class TaskRemindersTests {

    private static final Duration NOW = Duration.ZERO;

    @Autowired
    TaskReminders reminders;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    private TestUser asha;

    @BeforeEach
    void startFresh() throws Exception {
        jdbc.sql("DELETE FROM notifications").update();
        jdbc.sql("DELETE FROM tasks").update();
        jdbc.sql("DELETE FROM job_tries WHERE job = 'send-task-reminders'").update();
        asha = users.createAndLogIn();
    }

    @Test
    void sendsAReminderOnce() {
        UUID id = insert(asha, "Pay rent", NOW);

        reminders.sendReminders();
        reminders.sendReminders();

        EmailMessage email = onlyEmailTo(asha);
        assertThat(email.subject()).isEqualTo("Reminder: Pay rent");
        assertThat(email.paragraphs().getFirst()).isEqualTo("Pay rent – due on 15 June 2030 at 10:00");
        assertThat(email.button().address()).endsWith("/tasks/" + id);
        assertThat(isWaiting(id)).isFalse();
    }

    @Test
    void waitsForTheRightMoment() {
        UUID id = insert(asha, "Pay rent", Duration.ofMinutes(-2));

        reminders.sendReminders();

        assertThat(emails.sentTo(asha.email())).isEmpty();
        assertThat(isWaiting(id)).isTrue();
    }

    @Test
    void putsEverythingForOneUserInOneEmail() throws Exception {
        TestUser ravi = users.createAndLogIn();
        insert(asha, "Second", Duration.ofMinutes(1));
        insert(asha, "First", Duration.ofMinutes(5));
        insert(ravi, "Call Asha", NOW);

        reminders.sendReminders();

        assertThat(onlyEmailTo(asha).paragraphs().getFirst()).startsWith("First");
        assertThat(onlyEmailTo(asha).paragraphs().get(1)).startsWith("Second");
        assertThat(onlyEmailTo(asha).paragraphs().toString()).doesNotContain("Call Asha");
        assertThat(onlyEmailTo(ravi).subject()).isEqualTo("Reminder: Call Asha");
    }

    /** Our email account keeps a copy of every email. */
    @Test
    void neverSendsTheDescription() {
        UUID id = insert(asha, "Pay rent", NOW);
        change(id, "description = 'Account 1234 5678'");

        reminders.sendReminders();

        assertThat(onlyEmailTo(asha).paragraphs().toString()).doesNotContain("1234");
    }

    @Test
    void writesOnlyWhatTheTaskHas() {
        change(insert(asha, "No time", NOW), "due_time = NULL");
        reminders.sendReminders();
        assertThat(onlyEmailTo(asha).paragraphs().getFirst()).isEqualTo("No time – due on 15 June 2030");

        change(
                insert(asha, "No date", NOW),
                "due_on = NULL, due_time = NULL, reminder = 'CUSTOM', reminder_local = now()");
        reminders.sendReminders();
        assertThat(emails.sentTo(asha.email()).getLast().paragraphs().getFirst())
                .isEqualTo("No date");
    }

    @ParameterizedTest
    @ValueSource(strings = {"done_at = now()", "deleted_at = now()"})
    void sendsNothingForATaskThatIsGone(String change) {
        change(insert(asha, "Pay rent", NOW), change);

        reminders.sendReminders();

        assertThat(emails.sentTo(asha.email())).isEmpty();
    }

    @Test
    void aReminderCanBeLateButNotTooLate() {
        insert(asha, "11 hours late", Duration.ofHours(11));
        UUID tooLate = insert(asha, "13 hours late", Duration.ofHours(13));

        reminders.sendReminders();

        assertThat(onlyEmailTo(asha).subject()).isEqualTo("Reminder: 11 hours late");
        assertThat(isWaiting(tooLate)).isFalse();
    }

    @Test
    void triesAgainAfterAProblemWithTheEmail() {
        changeEmail(FakeEmailSender.BROKEN_ADDRESS + asha.email());
        UUID id = insert(asha, "Pay rent", NOW);

        reminders.sendReminders();
        assertThat(isWaiting(id)).isTrue();

        changeEmail(asha.email());
        jdbc.sql("UPDATE job_tries SET next_try_at = now() WHERE job = 'send-task-reminders'")
                .update();
        reminders.sendReminders();

        assertThat(onlyEmailTo(asha).subject()).isEqualTo("Reminder: Pay rent");
        assertThat(isWaiting(id)).isFalse();
    }

    @Test
    void waitsWhenTheUserGotEnoughEmails() {
        jdbc.sql("""
                INSERT INTO notifications (account_id, kind, source_id, due_at, sent_at)
                SELECT ?, 'TASK_REMINDER', gen_random_uuid(), now(), now() - i * INTERVAL '1 minute'
                FROM generate_series(1, 20) i
                """).param(asha.id()).update();
        UUID id = insert(asha, "Pay rent", NOW);

        reminders.sendReminders();
        assertThat(emails.sentTo(asha.email())).isEmpty();
        assertThat(isWaiting(id)).isTrue();

        // One day later.
        jdbc.sql("UPDATE notifications SET sent_at = sent_at - INTERVAL '1 day'")
                .update();
        reminders.sendReminders();
        assertThat(emails.sentTo(asha.email())).hasSize(1);
    }

    @Test
    void forgetsTheRemindersOfABlockedUser() {
        jdbc.sql("UPDATE accounts SET blocked_at = now(), block_reason = 'SPAM' WHERE id = ?")
                .param(asha.id())
                .update();
        UUID id = insert(asha, "Pay rent", NOW);

        reminders.sendReminders();

        assertThat(emails.sentTo(asha.email())).isEmpty();
        assertThat(isWaiting(id)).isFalse();
    }

    @Test
    void twoCopiesOfTheBackendSendOnlyOneEmail() {
        for (int i = 0; i < 10; i++) {
            insert(asha, "Task " + i, NOW);
        }

        CompletableFuture.allOf(
                        CompletableFuture.runAsync(reminders::sendReminders),
                        CompletableFuture.runAsync(reminders::sendReminders))
                .join();

        assertThat(onlyEmailTo(asha).subject()).isEqualTo("Reminder: 10 tasks");
    }

    private EmailMessage onlyEmailTo(TestUser user) {
        List<EmailMessage> sent = emails.sentTo(user.email());
        assertThat(sent).hasSize(1);

        return sent.getFirst();
    }

    /** @param late how long ago the reminder was due */
    private UUID insert(TestUser user, String title, Duration late) {
        return jdbc.sql("""
                        INSERT INTO tasks (account_id, title, due_on, due_time, reminder, remind_at)
                        VALUES (?, ?, DATE '2030-06-15', TIME '10:00', 'HOUR_BEFORE', ?) RETURNING id
                        """)
                .param(user.id())
                .param(title)
                .param(Timestamp.from(Instant.now().minus(late).truncatedTo(ChronoUnit.SECONDS)))
                .query(UUID.class)
                .single();
    }

    private void change(UUID id, String change) {
        jdbc.sql("UPDATE tasks SET %s WHERE id = ?".formatted(change)).param(id).update();
    }

    private void changeEmail(String email) {
        jdbc.sql("UPDATE accounts SET email = ? WHERE id = ?")
                .param(email)
                .param(asha.id())
                .update();
    }

    private boolean isWaiting(UUID id) {
        return jdbc.sql("SELECT remind_at IS NOT NULL FROM tasks WHERE id = ?")
                .param(id)
                .query(Boolean.class)
                .single();
    }
}
