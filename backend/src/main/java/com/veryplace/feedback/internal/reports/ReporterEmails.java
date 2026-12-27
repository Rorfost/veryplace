package com.veryplace.feedback.internal.reports;

import com.veryplace.common.DueWork;
import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.email.EmailButton;
import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import com.veryplace.feedback.CaseDecision;
import com.veryplace.feedback.WorkStatus;
import com.veryplace.feedback.internal.persistence.ReportCaseEntity;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportDecisionEntity;
import com.veryplace.feedback.internal.persistence.ReportDecisionRepository;
import com.veryplace.feedback.internal.persistence.ReportEntity;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells people that their report arrived, and later what we decided.
 *
 * <p>Nobody checked who owns the address. A stranger could type it to send something bad to its owner with our name. So
 * an email never holds the link or the words of the person, and one address gets only a few.
 */
@Component
@RequiredArgsConstructor
class ReporterEmails {

    private static final String JOB = "answer-reports";
    private static final String REPORT_PAGE = "/report";

    private static final RateLimit ARRIVED = new RateLimit("report-arrived-email", 5, Duration.ofDays(1));
    private static final RateLimit DECIDED = new RateLimit("report-decided-email", 5, Duration.ofDays(1));

    private static final Limit AT_ONCE = Limit.of(500);

    /** Such as "27 December 2026 at 14:05". We do not know the time zone of the person. */
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMMM uuuu 'at' HH:mm", Locale.UK).withZone(ZoneOffset.UTC);

    private static final String NOT_YOU =
            "If you did not report anything, somebody typed your address by mistake. You can ignore this email.";

    private final ReportRepository reports;
    private final ReportCaseRepository cases;
    private final ReportDecisionRepository decisions;
    private final DueWork dueWork;
    private final RateLimiter rateLimiter;
    private final EmailSender emailSender;
    private final FrontendProperties frontend;

    @Async
    @TransactionalEventListener
    void on(AnswerWanted event) {
        reports.findById(event.reportId()).ifPresent(report -> send(ARRIVED, arrived(report)));
    }

    /** A job and not an event, because one decision can answer hundreds of people. */
    @Scheduled(initialDelay = 2, fixedDelay = 5, timeUnit = TimeUnit.MINUTES)
    void answerReports() {
        dueWork.run(JOB, reports.findUnanswered(AT_ONCE), this::answer);
    }

    private void answer(UUID reportId) {
        ReportEntity report = reports.findById(reportId).orElse(null);

        // The same person may have reported the link two times, and got one answer for both.
        if (report == null || report.getAnsweredAt() != null) {
            return;
        }

        ReportCaseEntity reportCase = cases.findById(report.getCaseId()).orElseThrow();

        // Somebody reported the link again a moment ago, so the admin decides again.
        if (reportCase.getStatus() != WorkStatus.RESOLVED) {
            return;
        }

        ReportDecisionEntity decision =
                decisions.findAllByCaseIdOrderByIdDesc(reportCase.getId()).getFirst();

        // Over the limit, the report stays due, so the answer comes later.
        if (send(DECIDED, decided(report, reportCase, decision.getDecision()))) {
            reports.markAsAnswered(
                    reportCase.getId(), report.getReporterEmail(), decision.getCreatedAt(), Instant.now());
        }
    }

    /** Returns false when this address got enough emails for now. */
    private boolean send(RateLimit limit, EmailMessage email) {
        String who = email.to().toLowerCase(Locale.ROOT);

        if (!rateLimiter.tryOnce(limit, who)) {
            return false;
        }

        try {
            emailSender.send(email);
        } catch (EmailException exception) {
            rateLimiter.giveBack(limit, who);
            throw exception;
        }

        return true;
    }

    private static EmailMessage arrived(ReportEntity report) {
        return new EmailMessage(
                report.getReporterEmail(),
                "Your report has arrived",
                List.of(
                        "Thank you for telling us about something on VeryPlace. A person from our team looks at it and decides.",
                        "Then you get one more email with our decision.",
                        NOT_YOU),
                null);
    }

    private EmailMessage decided(ReportEntity report, ReportCaseEntity reportCase, CaseDecision decision) {
        boolean isStillOn = decision == CaseDecision.NOTHING_WRONG || decision == CaseDecision.TURNED_ON;

        var paragraphs = new ArrayList<String>();
        paragraphs.add("On %s (UTC), you reported a %s on VeryPlace."
                .formatted(
                        TIME.format(report.getCreatedAt()),
                        reportCase.getItemKind().name().toLowerCase(Locale.ROOT)));
        paragraphs.add(describe(decision));

        if (isStillOn) {
            paragraphs.add(
                    "Do you see it in another way? Report it again and tell us more in the details. You can also go to a court.");
        }

        paragraphs.add(NOT_YOU);

        return new EmailMessage(
                report.getReporterEmail(),
                "We decided about your report",
                paragraphs,
                isStillOn ? new EmailButton("Report it again", frontend.addressOf(REPORT_PAGE)) : null);
    }

    private static String describe(CaseDecision decision) {
        return switch (decision) {
            case TURNED_OFF ->
                "A person from our team looked at it and turned it off. Nobody can open it anymore. Thank you for your help.";
            case NOTHING_WRONG, TURNED_ON ->
                "A person from our team looked at it and found nothing that is against our rules, so we do not stop it.";
            case ITEM_GONE ->
                "Its owner deleted it before we decided, so nobody can open it anymore. Thank you for your help.";
        };
    }
}
