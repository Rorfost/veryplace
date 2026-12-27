package com.veryplace.feedback.internal.team;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TeamProperties;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tells the team that something new waits in the admin area. The email holds only numbers, because many people could read
 * an inbox, but only the admin can open the area.
 */
@Component
@RequiredArgsConstructor
class TeamAlerts {

    // Without a login, the pages of the admin do not exist. So the login page has to come first.
    private static final String REPORTS_PAGE = "/login?next=/admin/reports";
    private static final String FEEDBACK_PAGE = "/login?next=/admin/reports/feedback";

    /** Many people can report the same link in a short time. All copies of the backend share this limit. */
    private static final RateLimit ONE_EMAIL = new RateLimit("team-alert", 1, Duration.ofMinutes(15));

    private static final Limit AT_ONCE = Limit.of(1000);

    private final ReportRepository reports;
    private final FeedbackRepository feedback;
    private final RateLimiter rateLimiter;
    private final EmailSender emails;
    private final TeamProperties team;
    private final FrontendProperties frontend;

    @Scheduled(initialDelay = 1, fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    void tellTheTeam() {
        if (!team.hasEmail()) {
            return;
        }

        List<UUID> newReports = reports.findUntold(AT_ONCE);
        List<UUID> newMessages = feedback.findUntold(AT_ONCE);
        boolean isNothingNew = newReports.isEmpty() && newMessages.isEmpty();

        if (isNothingNew || !rateLimiter.tryOnce(ONE_EMAIL, team.email())) {
            return;
        }

        emails.send(somethingNew(newReports.size(), newMessages.size()));

        // Only now. When the email fails, the next one still counts them.
        reports.markAsTold(newReports, Instant.now());
        feedback.markAsTold(newMessages, Instant.now());
    }

    private EmailMessage somethingNew(int newReports, int newMessages) {
        String numbers = Stream.of(count(newReports, "report"), count(newMessages, "message"))
                .flatMap(Stream::ofNullable)
                .collect(Collectors.joining(" and "));

        return new EmailMessage(
                team.email(),
                numbers,
                List.of(
                        "People sent us something new. You can read it only in the admin area.",
                        "The next email comes in 15 minutes at the earliest. It counts everything that arrives until then."),
                newReports > 0
                        ? new EmailButton("Show the reports", frontend.addressOf(REPORTS_PAGE))
                        : new EmailButton("Show the feedback", frontend.addressOf(FEEDBACK_PAGE)));
    }

    /** Such as "2 new reports". Empty when there are none. */
    private static String count(int number, String thing) {
        return number == 0 ? null : "%d new %s%s".formatted(number, thing, number == 1 ? "" : "s");
    }
}
