package com.veryplace.files.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import com.veryplace.files.internal.persistence.FileRepository;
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

    private final FileRepository files;
    private final FileTraffic traffic;
    private final UsedSpace usedSpace;
    private final UsageProperties limits;
    private final RateLimiter rateLimiter;
    private final EmailSender emails;

    @Scheduled(initialDelay = 5, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    public void check() {
        traffic.deleteBefore(FileDownloads.firstDayOfTraffic());

        check(
                "space for files",
                usedSpace.countBytes(),
                limits.maxFiles(),
                "When it is full, nobody can upload a new file.");
        check(
                "traffic for files in 30 days",
                traffic.countAllBytes(FileDownloads.firstDayOfTraffic()),
                limits.maxTraffic(),
                "At 90%, visitors cannot download shared files anymore.");
        check(
                "space in the database",
                files.countBytesOfTheDatabase(),
                limits.maxDatabase(),
                "When it is full, nobody can save anything.");
    }

    private void check(String what, long used, DataSize max, String whatHappens) {
        double percent = 100.0 * used / max.toBytes();

        IntStream.of(LEVELS).filter(level -> percent >= level).findFirst().ifPresent(level -> {
            if (rateLimiter.tryOnce(ONCE_A_DAY, "%s %d".formatted(what, level))) {
                warn("%.0f%% of the %s is used".formatted(percent, what), used, max, whatHappens);
            }
        });
    }

    private void warn(String title, long used, DataSize max, String whatHappens) {
        String numbers = "%d MB of %d MB.".formatted(DataSize.ofBytes(used).toMegabytes(), max.toMegabytes());

        log.warn("{}: {} {}", title, numbers, whatHappens);

        if (!limits.teamEmail().isBlank()) {
            emails.send(new EmailMessage(
                    limits.teamEmail(),
                    title,
                    List.of(
                            numbers + " " + whatHappens,
                            "Choose a larger plan at the service, or make space. After that, change the setting of the"
                                    + " backend. \"Watch the Free Plans\" in docs/SETUP.md explains it."),
                    null));
        }
    }
}
