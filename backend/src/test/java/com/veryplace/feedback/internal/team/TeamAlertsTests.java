package com.veryplace.feedback.internal.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUsers;
import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TeamProperties;
import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import com.veryplace.feedback.CaseDecision;
import com.veryplace.feedback.ReportCases;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class TeamAlertsTests {

    // A new address for each test, because the limit really saves its numbers.
    private final String team = "team-" + UUID.randomUUID() + "@example.com";

    @Autowired
    ReportRepository reports;

    @Autowired
    FeedbackRepository feedback;

    @Autowired
    ReportCases cases;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    FrontendProperties frontend;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void startEmpty() {
        jdbc.sql("DELETE FROM report_cases").update();
        jdbc.sql("DELETE FROM feedback").update();
    }

    @ParameterizedTest
    @CsvSource({
        "1, 0, 1 new report, /admin/reports",
        "3, 0, 3 new reports, /admin/reports",
        "0, 1, 1 new message, /admin/reports/feedback",
        "2, 1, 2 new reports and 1 new message, /admin/reports",
    })
    void tellsTheNumbersAndNothingElse(int newReports, int newMessages, String subject, String page) {
        addReports("NEW", newReports);
        addMessages("NEW", newMessages);

        alertsFor(team).tellTheTeam();

        EmailMessage email = emails.sentTo(team).getFirst();
        assertThat(email.subject()).isEqualTo(subject);
        assertThat(email.button().address()).isEqualTo("http://localhost:3000/login?next=" + page);
        assertThat(String.join(" ", email.paragraphs()))
                .doesNotContain("/s/bad-link", "secret words", "ravi@example.com");
    }

    @Test
    void sendsOneEmailIn15Minutes() {
        addReports("NEW", 1);
        alertsFor(team).tellTheTeam();
        addReports("NEW", 2);
        addMessages("NEW", 1);
        alertsFor(team).tellTheTeam();

        assertThat(emails.sentTo(team)).hasSize(1);

        // Another address has its own limit, so this is the same as 15 minutes later.
        String later = "later-" + team;
        alertsFor(later).tellTheTeam();

        assertThat(emails.sentTo(later))
                .extracting(EmailMessage::subject)
                .containsExactly("2 new reports and 1 new message");
    }

    @Test
    void isQuietWhenNothingIsNew() {
        addReports("NEW", 1);
        addMessages("NEW", 1);
        alertsFor(team).tellTheTeam();
        // The admin was faster than the email.
        decideAbout(addReports("NEW", 2));
        addMessages("RESOLVED", 1);
        addMessages("IN_PROGRESS", 1);

        String later = "later-" + team;
        alertsFor(later).tellTheTeam();

        assertThat(emails.sentTo(later)).isEmpty();
    }

    @Test
    void neverCountsAReportFromBeforeTheDecision() {
        UUID caseId = addReports("NEW", 2);
        decideAbout(caseId);
        addReport(caseId);

        alertsFor(team).tellTheTeam();

        assertThat(emails.sentTo(team)).extracting(EmailMessage::subject).containsExactly("1 new report");
    }

    /** More people may report a link while the admin already looks at it. */
    @Test
    void countsANewReportInAnOpenCase() {
        addReports("IN_PROGRESS", 1);

        alertsFor(team).tellTheTeam();

        assertThat(emails.sentTo(team)).hasSize(1);
    }

    @Test
    void aFailedEmailLosesNothing() {
        String broken = FakeEmailSender.BROKEN_ADDRESS + team;
        addReports("NEW", 2);

        assertThatThrownBy(() -> alertsFor(broken).tellTheTeam()).isInstanceOf(EmailException.class);
        alertsFor(team).tellTheTeam();

        assertThat(emails.sentTo(team)).extracting(EmailMessage::subject).containsExactly("2 new reports");
    }

    /** Otherwise the next run would do nothing, and the admin would see a job that works. */
    @Test
    void triesAFailedEmailAgainInTheNextRun() {
        TeamAlerts alerts = alertsFor(FakeEmailSender.BROKEN_ADDRESS + team);
        addReports("NEW", 1);

        assertThatThrownBy(alerts::tellTheTeam).isInstanceOf(EmailException.class);
        assertThatThrownBy(alerts::tellTheTeam).isInstanceOf(EmailException.class);
    }

    @Test
    void withoutAnAddressNothingHappens() {
        addReports("NEW", 1);

        alertsFor("").tellTheTeam();

        assertThat(emails.sentTo("")).isEmpty();
        assertThat(jdbc.sql("SELECT count(*) FROM content_reports WHERE team_told_at IS NULL")
                        .query(Integer.class)
                        .single())
                .isEqualTo(1);
    }

    // Helpers

    private TeamAlerts alertsFor(String address) {
        return new TeamAlerts(reports, feedback, rateLimiter, emails, new TeamProperties(address), frontend);
    }

    /** All in one case. */
    private UUID addReports(String status, int number) {
        UUID caseId = jdbc.sql("""
                        INSERT INTO report_cases (id, shared_item_id, item_kind, link, status, last_report_at)
                        VALUES (uuidv7(), uuidv4(), 'LINK', '/s/bad-link', ?, now()) RETURNING id
                        """).param(status).query(UUID.class).single();

        for (int i = 0; i < number; i++) {
            addReport(caseId);
        }

        return caseId;
    }

    private void addReport(UUID caseId) {
        jdbc.sql("""
                        INSERT INTO content_reports (id, case_id, link, reason, details, reporter_email, created_at)
                        VALUES (uuidv7(), ?, '/s/bad-link', 'SPAM', 'secret words', 'ravi@example.com', now())
                        """).param(caseId).update();

        // A new report opens the case again.
        jdbc.sql("UPDATE report_cases SET status = 'NEW' WHERE id = ? AND status = 'RESOLVED'")
                .param(caseId)
                .update();
    }

    /** The item of these cases does not exist, so this is the only possible decision. */
    private void decideAbout(UUID caseId) {
        cases.decide(UUID.randomUUID(), caseId, CaseDecision.ITEM_GONE, null);
    }

    private void addMessages(String status, int number) {
        for (int i = 0; i < number; i++) {
            jdbc.sql("""
                            INSERT INTO feedback (id, account_id, kind, message, status, created_at)
                            VALUES (uuidv7(), uuidv4(), 'IDEA', 'secret words', ?, now())
                            """).params(List.of(status)).update();
        }
    }
}
