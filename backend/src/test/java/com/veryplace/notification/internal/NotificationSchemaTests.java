package com.veryplace.notification.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUsers;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.internal.persistence.NotificationEntity;
import com.veryplace.notification.internal.persistence.NotificationRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/** What the database keeps about messages, and for how long. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class NotificationSchemaTests {

    private static final Instant NINE = Instant.parse("2030-06-15T03:30:00Z");

    @Autowired
    NotificationRepository notifications;

    @Autowired
    NotificationCleanup cleanup;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    private UUID owner;

    @BeforeEach
    void createUser() throws Exception {
        owner = users.createAndLogIn().id();
    }

    /** Fails when somebody adds a kind in Java and forgets the database. */
    @ParameterizedTest
    @EnumSource
    void savesEveryKind(NotificationKind kind) {
        assertThat(save(kind, UUID.randomUUID(), NINE, Instant.now())).isNotNull();
    }

    @Test
    void neverSavesTheSameMessageTwoTimes() {
        UUID task = UUID.randomUUID();
        save(NotificationKind.TASK_REMINDER, task, NINE, Instant.now());

        assertThatThrownBy(() -> save(NotificationKind.TASK_REMINDER, task, NINE, Instant.now()))
                .isInstanceOf(DataIntegrityViolationException.class);

        // The user chose a new time for the same task.
        assertThat(save(NotificationKind.TASK_REMINDER, task, NINE.plusSeconds(60), Instant.now()))
                .isNotNull();
    }

    @Test
    void goesAwayWithTheAccount() {
        UUID id = save(NotificationKind.TASK_REMINDER, UUID.randomUUID(), NINE, Instant.now());

        jdbc.sql("DELETE FROM accounts WHERE id = ?").param(owner).update();

        assertThat(notifications.existsById(id)).isFalse();
    }

    @Test
    void forgetsAMessageAfter90Days() {
        Instant now = Instant.now();
        UUID old = save(NotificationKind.TASK_REMINDER, UUID.randomUUID(), NINE, now.minus(Duration.ofDays(91)));
        UUID almostOld = save(NotificationKind.TASK_REMINDER, UUID.randomUUID(), NINE, now.minus(Duration.ofDays(89)));

        cleanup.deleteOld();

        assertThat(notifications.existsById(old)).isFalse();
        assertThat(notifications.existsById(almostOld)).isTrue();
    }

    private UUID save(NotificationKind kind, UUID source, Instant dueAt, Instant sentAt) {
        return notifications
                .save(new NotificationEntity(owner, kind, source, dueAt, sentAt))
                .getId();
    }
}
