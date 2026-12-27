package com.veryplace.feedback.internal.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.email.EmailMessage;
import com.veryplace.feedback.CaseDecision;
import com.veryplace.feedback.ReportCases;
import com.veryplace.feedback.ReportReason;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.transaction.support.TransactionTemplate;

/** The emails to people who reported something, and to the owner of the reported item. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class ReportEmailTests {

    private static final String DETAILS = "Buy my things at https://evil.example";

    private static final String ARRIVED = "Your report has arrived";
    private static final String DECIDED = "We decided about your report";

    // A new address for each test, because the limits really save their numbers.
    private final String reporter = "ravi-" + UUID.randomUUID() + "@example.com";

    @Autowired
    ReportService reports;

    @Autowired
    ReportCases cases;

    @Autowired
    ReporterEmails reporterEmails;

    @Autowired
    OwnerEmails ownerEmails;

    @Autowired
    SharingService sharing;

    @Autowired
    TestUsers users;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ScheduledTaskHolder scheduledTasks;

    /** Shares the things that other people report. */
    TestUser asha;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbc.sql("DELETE FROM report_cases").update();

        asha = users.createAndLogIn();
    }

    // The report arrived

    @Test
    void tellsThatTheReportArrived() {
        SharedItem link = share(SharedItemKind.LINK);

        report(link, reporter);

        EmailMessage email = waitForEmail(reporter, ARRIVED);
        assertThat(email.button()).isNull();
        assertNoWordsOfTheReporter(email, link);
    }

    @Test
    void withoutAnAddressNobodyWaitsForAnEmail() {
        SharedItem link = share(SharedItemKind.LINK);

        report(link, null);
        decide(link, CaseDecision.NOTHING_WRONG, null);
        reporterEmails.answerReports();

        assertThat(numberOf("answered_at IS NOT NULL")).isZero();
    }

    /** Anybody can type the address of somebody else. */
    @Test
    void oneAddressGetsOnlyAFewEmails() {
        for (int i = 0; i < 7; i++) {
            SharedItem link = share(SharedItemKind.LINK);
            // Two ways to write the same address.
            report(link, i % 2 == 0 ? reporter : reporter.toUpperCase(Locale.ROOT));
            decide(link, CaseDecision.TURNED_OFF, BlockReason.SPAM);
        }

        reporterEmails.answerReports();

        // The other answers come later, so they are not lost.
        await().untilAsserted(() -> {
            assertThat(countEmails(DECIDED)).isEqualTo(5);
            assertThat(countEmails(ARRIVED)).isEqualTo(5);
        });
        assertThat(numberOf("answered_at IS NULL")).isEqualTo(2);
        await().during(Duration.ofMillis(300)).until(() -> countEmails(ARRIVED) == 5);
    }

    // Our decision

    @ParameterizedTest
    @EnumSource(SharedItemKind.class)
    void tellsWhatWeTurnedOff(SharedItemKind kind) {
        SharedItem item = share(kind);
        report(item, reporter);
        decide(item, CaseDecision.TURNED_OFF, BlockReason.PHISHING);

        reporterEmails.answerReports();

        EmailMessage email = waitForEmail(reporter, DECIDED);
        assertThat(email.paragraphs().getFirst())
                .contains("you reported a " + kind.name().toLowerCase(Locale.ROOT));
        assertThat(email.paragraphs().get(1)).contains("turned it off");
        assertThat(email.button()).isNull();
        assertNoWordsOfTheReporter(email, item);
    }

    @Test
    void saysHowToObjectWhenNothingIsWrong() {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);
        decide(link, CaseDecision.NOTHING_WRONG, null);

        reporterEmails.answerReports();

        EmailMessage email = waitForEmail(reporter, DECIDED);
        assertThat(email.paragraphs().get(1)).contains("found nothing that is against our rules");
        assertThat(email.paragraphs().get(2)).contains("Report it again", "court");
        assertThat(email.button().address()).isEqualTo("http://localhost:3000/report");
    }

    /** The answer always has the last decision, also when the first one was a mistake. */
    @Test
    void tellsTheLastDecision() {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);
        decide(link, CaseDecision.TURNED_OFF, BlockReason.SPAM);
        decide(link, CaseDecision.TURNED_ON, null);

        reporterEmails.answerReports();

        assertThat(waitForEmail(reporter, DECIDED).paragraphs().get(1)).contains("found nothing");
    }

    @Test
    void tellsThatTheOwnerDeletedIt() {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);
        transaction.executeWithoutResult(_ -> sharing.delete(asha.id(), link.id()));
        decide(link, CaseDecision.ITEM_GONE, null);

        reporterEmails.answerReports();

        assertThat(waitForEmail(reporter, DECIDED).paragraphs().get(1)).contains("Its owner deleted it");
    }

    @Test
    void everybodyGetsOneAnswer() {
        String other = "other-" + reporter;
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);
        report(link, reporter.toUpperCase(Locale.ROOT));
        report(link, other);
        decide(link, CaseDecision.TURNED_OFF, BlockReason.SPAM);

        reporterEmails.answerReports();
        reporterEmails.answerReports();

        await().untilAsserted(() -> assertThat(numberOf("answered_at IS NULL")).isZero());
        assertThat(countEmails(DECIDED)).isEqualTo(1);
        assertThat(waitForEmail(other, DECIDED)).isNotNull();
    }

    @Test
    void aNewReportWaitsForANewDecision() {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);
        reporterEmails.answerReports();
        assertThat(countEmails(DECIDED)).isZero();

        decide(link, CaseDecision.NOTHING_WRONG, null);
        reporterEmails.answerReports();
        report(link, reporter);
        reporterEmails.answerReports();
        assertThat(countEmails(DECIDED)).isEqualTo(1);

        decide(link, CaseDecision.TURNED_OFF, BlockReason.HARMFUL);
        reporterEmails.answerReports();
        assertThat(countEmails(DECIDED)).isEqualTo(2);
    }

    /** The job tries again later, see DueWork. The limit counts only emails that really go out. */
    @Test
    void aFailedEmailIsStillDue() {
        String broken = FakeEmailSender.BROKEN_ADDRESS + reporter;

        for (int i = 0; i < 6; i++) {
            SharedItem link = share(SharedItemKind.LINK);
            report(link, broken);
            decide(link, CaseDecision.NOTHING_WRONG, null);
        }

        // It stops after 5 errors in a row, so the last one is in the second run.
        reporterEmails.answerReports();
        reporterEmails.answerReports();

        await().untilAsserted(() -> assertThat(emailsTo(broken, DECIDED)).hasSize(6));
        assertThat(numberOf("answered_at IS NULL")).isEqualTo(6);
    }

    // The owner

    @ParameterizedTest
    @CsvSource({
        "SPAM, it looks like spam",
        "PHISHING, it may try to steal data from people",
        "HARMFUL, it may be harmful"
    })
    void tellsTheOwnerWhyTheLinkIsOff(BlockReason reason, String words) {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);

        decide(link, CaseDecision.TURNED_OFF, reason);

        EmailMessage email = waitForEmail(asha.email(), "We turned off your link");
        assertThat(email.paragraphs().getFirst()).contains("http://localhost:3000" + link.path(), words);
        assertThat(email.paragraphs().get(2)).contains("Send feedback", "court");
        assertThat(String.join(" ", email.paragraphs())).doesNotContain(DETAILS, reporter);
    }

    @Test
    void tellsTheOwnerThatTheLinkIsOnAgain() {
        SharedItem text = share(SharedItemKind.TEXT);
        report(text, reporter);
        decide(text, CaseDecision.TURNED_OFF, BlockReason.SPAM);
        waitForEmail(asha.email(), "We turned off your text");

        decide(text, CaseDecision.TURNED_ON, null);

        assertThat(waitForEmail(asha.email(), "Your text is on again")
                        .paragraphs()
                        .getFirst())
                .contains(text.path());
    }

    /** A report that was wrong should not worry anybody. */
    @Test
    void theOwnerHearsNothingWhenNothingIsWrong() {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);

        decide(link, CaseDecision.NOTHING_WRONG, null);

        assertNoEmailTo(asha);
    }

    @Test
    void aDeletedAccountGetsNoEmail() {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(asha.id())
                .update();

        decide(link, CaseDecision.TURNED_OFF, BlockReason.SPAM);

        assertNoEmailTo(asha);
    }

    @Test
    void aGuestHasNoAddressForAnEmail() {
        SharedItem link = share(SharedItemKind.LINK);
        jdbc.sql("""
                        UPDATE shared_items
                        SET account_id = NULL, guest_key_hash = '\\x01', expires_at = now() + interval '30 days'
                        WHERE id = ?
                        """).param(link.id()).update();
        report(link, reporter);

        decide(link, CaseDecision.TURNED_OFF, BlockReason.SPAM);

        assertNoEmailTo(asha);
        assertThat(jdbc.sql("SELECT count(*) FROM event_publication WHERE completion_date IS NULL")
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    /** Such as an email that failed, and the admin changed the decision before the next try. */
    @Test
    void anOldDecisionSendsNoEmail() {
        SharedItem link = share(SharedItemKind.LINK);
        report(link, reporter);
        decide(link, CaseDecision.TURNED_OFF, BlockReason.SPAM);
        waitForEmail(asha.email(), "We turned off your link");
        decide(link, CaseDecision.TURNED_ON, null);
        waitForEmail(asha.email(), "Your link is on again");

        UUID oldDecision = jdbc.sql("SELECT id FROM report_decisions ORDER BY id LIMIT 1")
                .query(UUID.class)
                .single();
        transaction.executeWithoutResult(_ -> ownerEmails.on(new CaseDecided(oldDecision)));

        await().during(Duration.ofMillis(300))
                .until(() -> emails.sentTo(asha.email()).size() == 2);
    }

    @Test
    void theJobRunsAutomatically() {
        assertThat(scheduledTasks.getScheduledTasks())
                .anyMatch(task -> task.toString().contains("ReporterEmails.answerReports"));
    }

    // Helpers

    private SharedItem share(SharedItemKind kind) {
        SharedItem item =
                transaction.execute(_ -> sharing.share(asha.id(), kind, null, new AccessRules(null, null, null)));

        // A report needs the website of a link, but not the content of the other kinds.
        if (kind == SharedItemKind.LINK) {
            jdbc.sql("INSERT INTO short_links (shared_item_id, target_url) VALUES (?, 'https://example.com')")
                    .param(item.id())
                    .update();
        }

        return item;
    }

    private void report(SharedItem item, String email) {
        // A new network each time, so the limit for one network does not matter here.
        reports.save(
                new ReportRequest(item.path(), ReportReason.SPAM, DETAILS, email),
                AccountTestConfiguration.newAddress());
    }

    private void decide(SharedItem item, CaseDecision decision, BlockReason reason) {
        UUID caseId = jdbc.sql("SELECT id FROM report_cases WHERE shared_item_id = ?")
                .param(item.id())
                .query(UUID.class)
                .single();

        cases.decide(UUID.randomUUID(), caseId, decision, reason);
    }

    private EmailMessage waitForEmail(String address, String subject) {
        return await().until(
                        () -> emailsTo(address, subject).stream().findFirst().orElse(null), email -> email != null);
    }

    private List<EmailMessage> emailsTo(String address, String subject) {
        return emails.sentTo(address).stream()
                .filter(email -> email.subject().equals(subject))
                .toList();
    }

    /** In both ways to write the address of the reporter. */
    private int countEmails(String subject) {
        return emailsTo(reporter, subject).size()
                + emailsTo(reporter.toUpperCase(Locale.ROOT), subject).size();
    }

    private void assertNoEmailTo(TestUser user) {
        await().during(Duration.ofMillis(300))
                .until(() -> emails.sentTo(user.email()).isEmpty());
    }

    /** Otherwise a stranger could send an advertisement to somebody with our name. */
    private static void assertNoWordsOfTheReporter(EmailMessage email, SharedItem item) {
        assertThat(String.join(" ", email.paragraphs())).doesNotContain("evil.example", item.path());
    }

    private int numberOf(String condition) {
        return jdbc.sql("SELECT count(*) FROM content_reports WHERE " + condition)
                .query(Integer.class)
                .single();
    }
}
