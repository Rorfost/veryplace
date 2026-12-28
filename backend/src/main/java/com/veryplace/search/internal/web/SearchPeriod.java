package com.veryplace.search.internal.web;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

/** How old a result can be. It counts back from now, so it is the same in every time zone. */
@RequiredArgsConstructor
enum SearchPeriod {
    WEEK(7),
    MONTH(30),
    YEAR(365);

    private final int days;

    Instant start() {
        return Instant.now().minus(Duration.ofDays(days));
    }
}
