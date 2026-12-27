package com.veryplace.common.internal.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.common.FailedEvents.WaitingEvents;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.core.EventPublicationRegistry;
import org.springframework.modulith.events.core.Staleness;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class FailedEventsTests {

    @Autowired
    DefaultFailedEvents failedEvents;

    @Autowired
    ApplicationEventPublisher events;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    TestEmails emails;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    EventPublicationRegistry registry;

    @Autowired
    Staleness staleness;

    @BeforeEach
    void startFresh() {
        jdbc.sql("DELETE FROM event_publication").update();
        jdbc.sql("DELETE FROM given_up_events").update();
        emails.startFresh();
    }

    @Test
    void sendsAnEmailAgainWhenTheServiceIsBack() {
        publishAndFail();
        emails.workAgain();

        failedEvents.tryAgain();

        await().untilAsserted(() -> assertThat(statuses()).isEmpty());
        assertThat(emails.tries()).isEqualTo(2);
    }

    @Test
    void waitsBeforeEveryNewTry() {
        publish();
        awaitFailure(1);

        // Too early. An email with a link would get no new link yet.
        failedEvents.tryAgain();
        triesStayAt(1);

        timePasses("3 minutes");
        failedEvents.tryAgain();
        awaitFailure(2);

        // Too early again.
        failedEvents.tryAgain();
        triesStayAt(2);

        jdbc.sql("UPDATE job_tries SET next_try_at = now()").update();
        failedEvents.tryAgain();
        awaitFailure(3);
    }

    /** With many emails, the copies surely meet at the same ones. */
    @Test
    void twoCopiesNeverSendTheSameEmail() {
        int count = 30;
        IntStream.range(0, count).forEach(_ -> publish());
        await().untilAsserted(() -> assertThat(statuses()).hasSize(count).containsOnly("FAILED"));
        timePasses("3 minutes");
        emails.workAgain();

        List<CompletableFuture<Void>> copies = Stream.generate(() -> CompletableFuture.runAsync(failedEvents::tryAgain))
                .limit(4)
                .toList();
        copies.forEach(CompletableFuture::join);

        await().untilAsserted(() -> assertThat(statuses()).isEmpty());
        await().during(Duration.ofMillis(300))
                .untilAsserted(() -> assertThat(emails.tries()).isEqualTo(2 * count));
    }

    @Test
    void givesUpAfterOneDayAndSaysIt(CapturedOutput output) {
        publishAndFail();
        timePasses("25 hours");

        failedEvents.tryAgain();

        assertThat(statuses()).isEmpty();
        assertThat(emails.tries()).isEqualTo(1);
        assertThat(output).contains("Gave up an event after one day, type=EmailWanted");
    }

    /** For example, the server stopped in the middle. Nobody would ever try such an event again. */
    @Test
    void findsAnEventThatNobodyFinished() {
        publishAndFail();
        emails.workAgain();
        jdbc.sql("""
                UPDATE event_publication
                SET status = 'PROCESSING',
                    publication_date = now() - INTERVAL '11 minutes',
                    last_resubmission_date = now() - INTERVAL '11 minutes'
                """).update();

        failedEvents.tryAgain();
        assertThat(statuses()).containsExactly("PROCESSING");

        registry.markStalePublicationsFailed(staleness);
        assertThat(statuses()).containsExactly("FAILED");

        failedEvents.tryAgain();

        await().untilAsserted(() -> assertThat(statuses()).isEmpty());
        assertThat(emails.tries()).isEqualTo(2);
    }

    // What the admin sees and can do

    @Test
    void showsWhatStillWaits() {
        publish();
        publish();
        await().untilAsserted(() -> assertThat(statuses()).containsExactly("FAILED", "FAILED"));

        WaitingEvents waiting = onlyWaiting();

        assertThat(waiting.kind()).isEqualTo("EmailWanted");
        assertThat(waiting.events()).isEqualTo(2);
        assertThat(waiting.tries()).isOne();
        assertThat(waiting.firstFailedAt()).isBefore(Instant.now());
        assertThat(waiting.nextTryAt())
                .isCloseTo(waiting.firstFailedAt().plus(2, ChronoUnit.MINUTES), within(1, ChronoUnit.SECONDS));

        timePasses("3 minutes");
        failedEvents.tryAgain();
        await().untilAsserted(() -> assertThat(emails.tries()).isEqualTo(4));
        await().untilAsserted(() -> assertThat(statuses()).containsExactly("FAILED", "FAILED"));

        assertThat(onlyWaiting().tries()).isEqualTo(2);
        assertThat(onlyWaiting().nextTryAt())
                .isCloseTo(Instant.now().plus(5, ChronoUnit.MINUTES), within(10, ChronoUnit.SECONDS));
    }

    @Test
    void theAdminDoesNotHaveToWait() {
        publishAndFail();
        failedEvents.tryAgain();
        awaitFailure(2);
        emails.workAgain();

        // It failed only a moment ago. A new link is not possible yet, and then the email would be lost.
        failedEvents.tryAllAgain();
        triesStayAt(2);

        lastTryWas("3 minutes");
        failedEvents.tryAgain();
        triesStayAt(2);

        failedEvents.tryAllAgain();
        await().untilAsserted(() -> assertThat(statuses()).isEmpty());
        assertThat(emails.tries()).isEqualTo(3);
        assertThat(failedEvents.findWaiting()).isEmpty();
    }

    @Test
    void remembersForThirtyDaysWhatItGaveUp() {
        publishAndFail();
        timePasses("25 hours");
        failedEvents.tryAgain();

        assertThat(failedEvents.findGivenUp()).singleElement().satisfies(givenUp -> {
            assertThat(givenUp.kind()).isEqualTo("EmailWanted");
            assertThat(givenUp.events()).isOne();
            assertThat(givenUp.lastGivenUpAt()).isCloseTo(Instant.now(), within(10, ChronoUnit.SECONDS));
        });

        jdbc.sql("UPDATE given_up_events SET given_up_at = now() - INTERVAL '31 days'")
                .update();
        failedEvents.tryAgain();

        assertThat(failedEvents.findGivenUp()).isEmpty();
    }

    private WaitingEvents onlyWaiting() {
        assertThat(failedEvents.findWaiting()).hasSize(1);

        return failedEvents.findWaiting().getFirst();
    }

    private void lastTryWas(String ago) {
        jdbc.sql("UPDATE event_publication SET last_resubmission_date = now() - CAST(? AS INTERVAL)")
                .param(ago)
                .update();
    }

    private void publish() {
        transaction.executeWithoutResult(_ -> events.publishEvent(new EmailWanted(UUID.randomUUID())));
    }

    /** It failed some minutes ago, so its next try is possible now. */
    private void publishAndFail() {
        publish();
        awaitFailure(1);
        timePasses("3 minutes");
    }

    private void timePasses(String time) {
        jdbc.sql("UPDATE event_publication SET publication_date = publication_date - CAST(? AS INTERVAL)")
                .param(time)
                .update();
    }

    private void triesStayAt(int tries) {
        await().during(Duration.ofMillis(300))
                .untilAsserted(() -> assertThat(emails.tries()).isEqualTo(tries));
    }

    private void awaitFailure(int tries) {
        await().untilAsserted(() -> {
            assertThat(emails.tries()).isEqualTo(tries);
            assertThat(statuses()).containsExactly("FAILED");
        });
    }

    private List<String> statuses() {
        return jdbc.sql("SELECT status FROM event_publication")
                .query(String.class)
                .list();
    }

    record EmailWanted(UUID accountId) {}

    /** Spring puts a proxy around it, so a test must use its methods and not its fields. */
    static class TestEmails {

        private final AtomicInteger tries = new AtomicInteger();
        private volatile boolean works;

        int tries() {
            return tries.get();
        }

        void startFresh() {
            tries.set(0);
            works = false;
        }

        void workAgain() {
            works = true;
        }

        // The same two annotations as on our real emails.
        @Async
        @TransactionalEventListener
        void on(EmailWanted event) throws InterruptedException {
            tries.incrementAndGet();
            // A real email needs some time too. Only then can two copies meet at the same one.
            TimeUnit.MILLISECONDS.sleep(200);

            if (!works) {
                throw new IllegalStateException("Expected by the test");
            }
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class EmailConfiguration {

        @Bean
        TestEmails testEmails() {
            return new TestEmails();
        }
    }
}
