package com.veryplace.common.internal.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TooManyRequestsException;
import com.zaxxer.hikari.HikariDataSource;
import io.github.bucket4j.TimeMeter;
import java.sql.Connection;
import java.time.Duration;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class DefaultRateLimiterTests {

    private static final RateLimit THREE_PER_HOUR = new RateLimit("test", 3, Duration.ofHours(1));

    // A new person for each test, because these tests really save their numbers.
    private final String who = UUID.randomUUID().toString();
    private final TestClock clock = new TestClock();

    private RateLimiter limiter;

    @Autowired
    DataSource database;

    @Autowired
    JdbcClient jdbc;

    /** The one that the app uses. */
    @Autowired
    RateLimiter appLimiter;

    @BeforeEach
    void createLimiter() {
        limiter = new DefaultRateLimiter(database, clock);
    }

    @Test
    void refusesWhenThereAreNoTriesLeft() {
        useAllTries();

        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isFalse();
    }

    /**
     * Some services count a try while they already hold a connection. When it needed a second one from the same place,
     * a few people at the same moment would wait for each other.
     */
    @Test
    void doesNotNeedAConnectionThatOthersHold() throws Exception {
        int all = database.unwrap(HikariDataSource.class).getMaximumPoolSize();
        var busy = new ArrayList<Connection>();

        try {
            for (int i = 0; i < all; i++) {
                busy.add(database.getConnection());
            }

            assertTimeoutPreemptively(
                    Duration.ofSeconds(5),
                    () -> assertThat(appLimiter.tryOnce(THREE_PER_HOUR, who)).isTrue());
        } finally {
            for (Connection connection : busy) {
                connection.close();
            }
        }
    }

    @Test
    void givesTriesBackOneByOne() {
        useAllTries();

        clock.pass(Duration.ofMinutes(19));
        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isFalse();

        clock.pass(Duration.ofMinutes(1));
        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isTrue();
        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isFalse();
    }

    @Test
    void tellsHowLongToWait() {
        useAllTries();
        clock.pass(Duration.ofMinutes(19));

        assertThatThrownBy(() -> limiter.check(THREE_PER_HOUR, who))
                .isInstanceOfSatisfying(TooManyRequestsException.class, exception -> {
                    var seconds = Long.parseLong(exception.getHeaders().getFirst(HttpHeaders.RETRY_AFTER));

                    assertThat(seconds).isBetween(60L, 61L);
                });
    }

    @Test
    void countsEachPersonAndEachLimitAlone() {
        useAllTries();

        assertThat(limiter.tryOnce(THREE_PER_HOUR, "someone else " + who)).isTrue();
        assertThat(limiter.tryOnce(new RateLimit("other", 3, Duration.ofHours(1)), who))
                .isTrue();
    }

    @Test
    void aTryThatWeGiveBackDoesNotCount() {
        for (int i = 0; i < 10; i++) {
            limiter.check(THREE_PER_HOUR, who);
            limiter.giveBack(THREE_PER_HOUR, who);
        }

        useAllTries();
        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isFalse();

        limiter.giveBack(THREE_PER_HOUR, who);
        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isTrue();
    }

    @Test
    void givingBackTooOftenGivesNoExtraTries() {
        limiter.check(THREE_PER_HOUR, who);

        for (int i = 0; i < 5; i++) {
            limiter.giveBack(THREE_PER_HOUR, who);
        }

        useAllTries();
        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isFalse();
    }

    @Test
    void countsWorkOnlyWhenItSucceeds() {
        var done = new AtomicInteger();

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> limiter.runOnce(THREE_PER_HOUR, who, () -> {
                        throw new IllegalStateException("Expected by the test");
                    }))
                    .isInstanceOf(IllegalStateException.class);
        }

        for (int i = 0; i < 3; i++) {
            assertThat(limiter.runOnce(THREE_PER_HOUR, who, done::incrementAndGet))
                    .isTrue();
        }

        assertThat(limiter.runOnce(THREE_PER_HOUR, who, done::incrementAndGet)).isFalse();
        assertThat(done).hasValue(3);
    }

    @Test
    void usesChangedNumbersAtOnce() {
        useAllTries();

        assertThat(limiter.tryOnce(new RateLimit("test", 4, Duration.ofHours(1)), who))
                .isTrue();
    }

    @Test
    void sharesTheNumbersBetweenTwoCopiesOfTheBackend() {
        var otherCopy = new DefaultRateLimiter(database, clock);

        limiter.check(THREE_PER_HOUR, who);
        otherCopy.check(THREE_PER_HOUR, who);
        limiter.check(THREE_PER_HOUR, who);

        assertThat(otherCopy.tryOnce(THREE_PER_HOUR, who)).isFalse();
    }

    @Test
    void neverAllowsMoreWhenManyRequestsComeAtTheSameMoment() throws Exception {
        try (var threads = Executors.newFixedThreadPool(20)) {
            Callable<Boolean> oneTry = () -> limiter.tryOnce(THREE_PER_HOUR, who);
            var results =
                    threads.invokeAll(Stream.generate(() -> oneTry).limit(40).toList());

            int allowed = 0;
            for (var result : results) {
                allowed += result.get() ? 1 : 0;
            }

            assertThat(allowed).isEqualTo(3);
        }
    }

    @Test
    void deletesOnlyRowsThatAreNoLongerNeeded() {
        var copy = new DefaultRateLimiter(database, TimeMeter.SYSTEM_MILLISECONDS);
        var veryShort = new RateLimit("short", 1, Duration.ofMillis(100));

        jdbc.sql("DELETE FROM rate_limits").update();
        useAllTries();
        copy.check(veryShort, who);
        assertThat(countRows()).isEqualTo(2);

        await().untilAsserted(() -> {
            copy.deleteOldRows();

            assertThat(countRows()).isEqualTo(1);
        });

        assertThat(limiter.tryOnce(THREE_PER_HOUR, who)).isFalse();
    }

    private void useAllTries() {
        for (int i = 0; i < THREE_PER_HOUR.times(); i++) {
            limiter.check(THREE_PER_HOUR, who);
        }
    }

    private int countRows() {
        return jdbc.sql("SELECT count(*) FROM rate_limits").query(Integer.class).single();
    }

    /** Lets a test move the time forward without waiting. */
    private static class TestClock implements TimeMeter {

        private long nanos = Duration.ofMillis(System.currentTimeMillis()).toNanos();

        void pass(Duration time) {
            nanos += time.toNanos();
        }

        @Override
        public long currentTimeNanos() {
            return nanos;
        }

        @Override
        public boolean isWallClockBased() {
            return true;
        }
    }
}
