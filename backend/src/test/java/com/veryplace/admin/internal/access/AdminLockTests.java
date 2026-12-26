package com.veryplace.admin.internal.access;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class AdminLockTests {

    private static final Instant START = Instant.parse("2026-12-26T08:00:00Z");

    private final MockHttpSession login = new MockHttpSession();

    @Test
    void isLockedUntilSomebodyOpensIt() {
        assertThat(AdminLock.use(login, START)).isFalse();
        assertThat(AdminLock.findEnd(login, START)).isEmpty();

        AdminLock.open(login, START);

        assertThat(AdminLock.use(login, START)).isTrue();
    }

    @Test
    void locksAfter30MinutesWithoutUse() {
        AdminLock.open(login, START);

        assertThat(AdminLock.findEnd(login, START)).hasValue(START.plus(Duration.ofMinutes(30)));
        assertThat(AdminLock.use(login, START.plus(Duration.ofMinutes(30)))).isFalse();
    }

    @Test
    void everyUseStartsTheBreakAgainButLookingDoesNot() {
        AdminLock.open(login, START);

        AdminLock.findEnd(login, START.plus(Duration.ofMinutes(10)));
        assertThat(AdminLock.findEnd(login, START)).hasValue(START.plus(Duration.ofMinutes(30)));

        AdminLock.use(login, START.plus(Duration.ofMinutes(20)));
        assertThat(AdminLock.findEnd(login, START)).hasValue(START.plus(Duration.ofMinutes(50)));
    }

    @Test
    void locksAfter8HoursAlsoWhenItIsUsedAllTheTime() {
        AdminLock.open(login, START);

        for (int minutes = 20; minutes < 8 * 60; minutes += 20) {
            assertThat(AdminLock.use(login, START.plus(Duration.ofMinutes(minutes))))
                    .as("after %d minutes", minutes)
                    .isTrue();
        }

        assertThat(AdminLock.findEnd(login, START.plus(Duration.ofHours(7)))).hasValue(START.plus(Duration.ofHours(8)));
        assertThat(AdminLock.use(login, START.plus(Duration.ofHours(8)))).isFalse();
    }
}
