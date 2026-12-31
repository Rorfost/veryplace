package com.veryplace.sharing.internal.access;

import com.veryplace.sharing.errors.InvalidEndDateException;
import com.veryplace.sharing.errors.InvalidOpenLimitException;
import com.veryplace.sharing.errors.InvalidOpeningDateException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

/** Which end dates and limits an owner can choose. */
final class RuleLimits {

    private static final Duration MIN_LIFETIME = Duration.ofMinutes(1);

    /** Finds typing mistakes, such as 2062 instead of 2026. */
    private static final int MAX_LIFETIME_IN_YEARS = 10;

    private static final int MAX_OPEN_LIMIT = 1_000_000;

    private RuleLimits() {}

    /** @param expiresAt {@code null} when the item has no end */
    static void checkEndDate(Instant expiresAt) {
        if (expiresAt == null) {
            return;
        }

        Instant first = Instant.now().plus(MIN_LIFETIME);

        if (expiresAt.isBefore(first) || expiresAt.isAfter(latestDate())) {
            throw new InvalidEndDateException();
        }
    }

    /**
     * A time that is over is fine, because then the link is open. The owner can save the same rules again after the date.
     *
     * @param opensAt {@code null} when the item works at once
     * @param expiresAt {@code null} when the item has no end
     */
    static void checkOpeningDate(Instant opensAt, Instant expiresAt) {
        if (opensAt != null && (opensAt.isAfter(latestDate()) || (expiresAt != null && !opensAt.isBefore(expiresAt)))) {
            throw new InvalidOpeningDateException();
        }
    }

    private static Instant latestDate() {
        return Instant.now()
                .atOffset(ZoneOffset.UTC)
                .plusYears(MAX_LIFETIME_IN_YEARS)
                .toInstant();
    }

    /** @param maxOpens {@code null} when there is no limit */
    static void checkOpenLimit(Integer maxOpens) {
        if (maxOpens != null && (maxOpens < 1 || maxOpens > MAX_OPEN_LIMIT)) {
            throw new InvalidOpenLimitException();
        }
    }
}
