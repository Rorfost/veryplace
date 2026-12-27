package com.veryplace.files.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TeamProperties;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import com.veryplace.files.FileNumbers.Space;
import com.veryplace.files.internal.persistence.FileTraffic;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/** Tells the team before the plans of our services are used up, so nobody has to find out from an angry user. */
@Slf4j
@Component
@RequiredArgsConstructor
public class UsageWarnings {

    /** In percent, the highest first. */
    private static final int[] LEVELS = {95, 80};

    /** For each level. All copies of the backend share it, so the team gets only one email. */
    private static final RateLimit ONCE_A_DAY = new RateLimit("usage-warning", 1, Duration.ofDays(1));

    private final AppUsage usage;
    private final FileTraffic traffic;
    private final TeamProperties team;
    private final RateLimiter rateLimiter;
    private final EmailSender emails;

    @Scheduled(initialDelay = 5, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    public void check() {
        traffic.deleteBefore(FileDownloads.firstDayOfTraffic());

        check("space for files", usage.ofStorage(), "When it is full, nobody can upload a new file.");
        check(
                "traffic for files in 30 days",
                usage.ofTraffic(),
                "At 90%, visitors cannot download shared files anymore.");
        check("space in the database", usage.ofDatabase(), "When it is full, nobody can save anything.");
    }

    private void check(String what, Space space, String whatHappens) {
        double percent = 100.0 * space.usedBytes() / space.maxBytes();

        IntStream.of(LEVELS).filter(level -> percent >= level).findFirst().ifPresent(level -> {
            if (rateLimiter.tryOnce(ONCE_A_DAY, "%s %d".formatted(what, level))) {
                warn("%.0f%% of the %s is used".formatted(percent, what), space, whatHappens);
            }
        });
    }

    private void warn(String title, Space space, String whatHappens) {
        String numbers = "%d MB of %d MB.".formatted(toMegabytes(space.usedBytes()), toMegabytes(space.maxBytes()));

        log.warn("{}: {} {}", title, numbers, whatHappens);

        if (team.hasEmail()) {
            emails.send(new EmailMessage(
                    team.email(),
                    title,
                    List.of(
                            numbers + " " + whatHappens,
                            "Choose a larger plan at the service, or make space. After that, change the setting of the"
                                    + " backend. \"Watch the Free Plans\" in docs/SETUP.md explains it."),
                    null));
        }
    }

    private static long toMegabytes(long bytes) {
        return DataSize.ofBytes(bytes).toMegabytes();
    }
}
