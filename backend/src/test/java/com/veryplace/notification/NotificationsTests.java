package com.veryplace.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import com.veryplace.notification.Notification.Item;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class NotificationsTests {

    private static final Instant NINE = Instant.now().truncatedTo(ChronoUnit.HOURS);

    @Autowired
    Notifications notifications;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    private TestUser asha;

    /** The limit counts the emails of all users, so other tests must not leave any. */
    @BeforeEach
    void startFresh() throws Exception {
        jdbc.sql("DELETE FROM notifications").update();
        asha = users.createAndLogIn();
    }

    @Test
    void sendsOneThing() {
        Item task = task("Pay rent", "Due on 15 June 2030 at 10:00");

        assertThat(send(task)).isTrue();

        EmailMessage email = onlyEmail();
        assertThat(email.subject()).isEqualTo("Reminder: Pay rent");
        assertThat(email.paragraphs().getFirst()).isEqualTo("Pay rent – Due on 15 June 2030 at 10:00");
        assertThat(email.button().address()).endsWith("/tasks/" + task.sourceId());
    }

    @Test
    void sendsManyThingsInOneEmail() {
        assertThat(send(task("Pay rent", null), task("Call mom", null))).isTrue();

        EmailMessage email = onlyEmail();
        assertThat(email.subject()).isEqualTo("Reminder: 2 tasks");
        assertThat(email.paragraphs()).startsWith("Pay rent", "Call mom");
        assertThat(email.button().address()).endsWith("/tasks");
    }

    @Test
    void neverSendsTheSameThingTwoTimes() {
        Item old = task("Pay rent", null);
        send(old);

        // Nothing is new, so no email.
        assertThat(send(old)).isTrue();
        assertThat(emails.sentTo(asha.email())).hasSize(1);

        // Only the new one is in the next email.
        send(old, task("Call mom", null));
        assertThat(emails.sentTo(asha.email())).hasSize(2);
        assertThat(emails.sentTo(asha.email()).getLast().subject()).isEqualTo("Reminder: Call mom");
    }

    @Test
    void sendsTheSameThingForANewMoment() {
        Item task = task("Pay rent", null);
        send(task);

        send(new Item(task.sourceId(), NINE.plusSeconds(3600), task.title(), null));

        assertThat(emails.sentTo(asha.email())).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"deleted_at = now()", "blocked_at = now(), block_reason = 'SPAM'"})
    void sendsNothingToAClosedAccount(String change) {
        jdbc.sql("UPDATE accounts SET %s WHERE id = ?".formatted(change))
                .param(asha.id())
                .update();

        assertThat(send(task("Pay rent", null))).isTrue();

        assertThat(emails.sentTo(asha.email())).isEmpty();
        assertThat(countSaved()).isZero();
    }

    /** Otherwise nobody would send it again. */
    @Test
    void remembersOnlyWhatReallyWentOut() {
        String broken = FakeEmailSender.BROKEN_ADDRESS + asha.email();
        jdbc.sql("UPDATE accounts SET email = ? WHERE id = ?")
                .param(broken)
                .param(asha.id())
                .update();
        Item task = task("Pay rent", null);

        assertThatThrownBy(() -> send(task)).isInstanceOf(EmailException.class);
        assertThat(countSaved()).isZero();

        jdbc.sql("UPDATE accounts SET email = ? WHERE id = ?")
                .param(asha.email())
                .param(asha.id())
                .update();
        assertThat(send(task)).isTrue();
        assertThat(emails.sentTo(asha.email())).hasSize(1);
    }

    // Limits

    @Test
    void oneUserGetsAtMost20EmailsADay() throws Exception {
        insertEmails(asha, 19, "23 hours");
        insertEmails(asha, 100, "25 hours");
        assertThat(send(task("the 20th", null), task("in the same email", null)))
                .isTrue();

        assertThat(send(task("the 21st", null))).isFalse();
        assertThat(emails.sentTo(asha.email())).hasSize(1);

        // Another user still gets everything.
        TestUser ravi = users.createAndLogIn();
        assertThat(notifications.send(
                        new Notification(ravi.id(), NotificationKind.TASK_REMINDER, List.of(task("Call Asha", null)))))
                .isTrue();
    }

    /** So the emails for a login or a new password always have room. */
    @Test
    void allUsersTogetherGetAtMost300EmailsADay() throws Exception {
        TestUser ravi = users.createAndLogIn();
        insertEmails(ravi, 299, "23 hours");
        insertEmails(ravi, 100, "25 hours");
        assertThat(send(task("the 300th", null))).isTrue();

        assertThatThrownBy(() -> send(task("the 301st", null))).isInstanceOf(IllegalStateException.class);
        assertThat(emails.sentTo(asha.email())).hasSize(1);
    }

    /** Titles are private, so they must not appear in the logs. */
    @Test
    void neverShowsTheTitleInALog() {
        var notification =
                new Notification(asha.id(), NotificationKind.TASK_REMINDER, List.of(task("Secret plan", "Secret")));

        assertThat(notification.toString()).doesNotContain("Secret");
    }

    private boolean send(Item... items) {
        return notifications.send(new Notification(asha.id(), NotificationKind.TASK_REMINDER, List.of(items)));
    }

    private static Item task(String title, String details) {
        return new Item(UUID.randomUUID(), NINE, title, details);
    }

    private EmailMessage onlyEmail() {
        List<EmailMessage> sent = emails.sentTo(asha.email());
        assertThat(sent).hasSize(1);

        return sent.getFirst();
    }

    /** Each one is its own email with two things in it. */
    private void insertEmails(TestUser user, int count, String ago) {
        jdbc.sql("""
                INSERT INTO notifications (account_id, kind, source_id, due_at, sent_at)
                SELECT :accountId, 'TASK_REMINDER', gen_random_uuid(), now(),
                    now() - CAST(:ago AS INTERVAL) + i * INTERVAL '1 millisecond'
                FROM generate_series(1, :count) i, generate_series(1, 2)
                """)
                .param("accountId", user.id())
                .param("ago", ago)
                .param("count", count)
                .update();
    }

    private long countSaved() {
        return jdbc.sql("SELECT count(*) FROM notifications WHERE account_id = ?")
                .param(asha.id())
                .query(Long.class)
                .single();
    }
}
