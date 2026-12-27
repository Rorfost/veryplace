package com.veryplace.feedback.internal.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class ReportControllerTests {

    private static final String WEBSITE = "https://example.com/win-a-prize?id=7";
    private static final AccessRules NO_RULES = new AccessRules(null, null, null);

    // A new network for each test, because the limits really save their numbers.
    private final String visitor = AccountTestConfiguration.newAddress();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    SharingService sharing;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    ReportCleanup cleanup;

    @Autowired
    ScheduledTaskHolder scheduledTasks;

    /** Shares the things that other people report. */
    TestUser asha;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbc.sql("DELETE FROM report_cases").update();

        asha = users.createAndLogIn();
    }

    @Test
    void savesTheReportWithProof() throws Exception {
        UUID linkId = createLink();
        String link = linkOf(linkId);

        report(Map.of(
                        "link", link,
                        "reason", "PHISHING",
                        "details", "  It asks for my bank password.\nIt looks like my bank. ",
                        "email", " ravi@example.com "))
                .andExpect(status().isCreated())
                .andExpect(content().string(""));

        assertThat(saved())
                .singleElement()
                .satisfies(row -> assertThat(row)
                        .containsEntry("shared_item_id", linkId)
                        .containsEntry("item_owner_id", asha.id())
                        .containsEntry("item_kind", "LINK")
                        .containsEntry("link", link)
                        .containsEntry("target_url", WEBSITE)
                        .containsEntry("reason", "PHISHING")
                        .containsEntry("details", "It asks for my bank password.\nIt looks like my bank.")
                        .containsEntry("reporter_email", "ravi@example.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"SPAM", "PHISHING", "HARMFUL"})
    void aLinkAndAReasonAreEnough(String reason) throws Exception {
        report(Map.of("link", linkOf(createLink()), "reason", reason, "details", " ", "email", ""))
                .andExpect(status().isCreated());

        assertThat(saved())
                .singleElement()
                .satisfies(row -> assertThat(row)
                        .containsEntry("reason", reason)
                        .containsEntry("details", null)
                        .containsEntry("reporter_email", null));
    }

    @ParameterizedTest
    @EnumSource(SharedItemKind.class)
    void everyKindCanBeReported(SharedItemKind kind) throws Exception {
        String link =
                kind == SharedItemKind.LINK ? linkOf(createLink()) : share(kind).path();

        report(link).andExpect(status().isCreated());

        assertThat(saved())
                .singleElement()
                .satisfies(row -> assertThat(row)
                        .containsEntry("item_kind", kind.name())
                        .containsEntry("target_url", kind == SharedItemKind.LINK ? WEBSITE : null));
    }

    @Test
    void somethingFromAGuestHasNoOwner() throws Exception {
        UUID linkId = createLink();
        jdbc.sql("""
                        UPDATE shared_items
                        SET account_id = NULL, guest_key_hash = '\\x01', expires_at = now() + interval '30 days'
                        WHERE id = ?
                        """).param(linkId).update();

        report(linkOf(linkId)).andExpect(status().isCreated());

        assertThat(saved()).singleElement().satisfies(row -> assertThat(row).containsEntry("item_owner_id", null));
    }

    // The link

    @Test
    void findsALinkByItsNameToo() throws Exception {
        String username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, asha.id())
                .update();
        SharedItem text =
                transaction.execute(_ -> sharing.share(asha.id(), SharedItemKind.TEXT, "win-a-prize", NO_RULES));

        report("/s/" + username.toUpperCase(Locale.ROOT) + "/Win-A-Prize").andExpect(status().isCreated());

        assertThat(saved())
                .singleElement()
                .satisfies(row -> assertThat(row)
                        .containsEntry("shared_item_id", text.id())
                        .containsEntry("link", "/s/" + username + "/win-a-prize"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"#the-key", "?from=chat", "?from=chat#the-key"})
    void neverSavesTheKeyOfASecret(String end) throws Exception {
        String link = share(SharedItemKind.SECRET).path();

        report(link + end).andExpect(status().isCreated());

        assertThat(saved()).singleElement().satisfies(row -> assertThat(row).containsEntry("link", link));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/s/doesnotexist", "/s/nobody/my-trip", "/s/", "/files", "https://example.com/s/abc"})
    void refusesALinkThatDoesNotExist(String link) throws Exception {
        report(link)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_NOT_FOUND"));

        assertThat(saved()).isEmpty();
    }

    /** The owner can turn it on again. */
    @Test
    void aLinkThatIsTurnedOffCanBeReported() throws Exception {
        UUID linkId = createLink();
        sharing.change(asha.id(), linkId, new RuleChanges(null, null, null, null, true));

        report(linkOf(linkId)).andExpect(status().isCreated());

        assertThat(saved()).hasSize(1);
    }

    @Test
    void saysWhenTheLinkIsAlreadyStopped() throws Exception {
        UUID linkId = createLink();
        sharing.block(linkId, BlockReason.SPAM);

        report(linkOf(linkId))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("SHARED_ITEM_BLOCKED"));

        assertThat(saved()).isEmpty();
    }

    // Wrong input

    @Test
    void somethingElseNeedsDetails() throws Exception {
        String link = linkOf(createLink());

        report(Map.of("link", link, "reason", "OTHER", "details", " \n "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REPORT_DETAILS_NEEDED"));
        report(Map.of("link", link, "reason", "OTHER", "details", "This is a photo of me."))
                .andExpect(status().isCreated());

        assertThat(saved()).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({"link, ' '", "reason, BORING", "email, ravi", "email, ravi@localhost"})
    void refusesAWrongField(String field, String value) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("link", linkOf(createLink()), "reason", "SPAM"));
        body.put(field, value);

        report(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(field));

        assertThat(saved()).isEmpty();
    }

    @Test
    void detailsCanHave2000Characters() throws Exception {
        String link = linkOf(createLink());

        report(Map.of("link", link, "reason", "SPAM", "details", "a".repeat(2001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("details"));
        report(Map.of("link", link, "reason", "SPAM", "details", "a".repeat(2000)))
                .andExpect(status().isCreated());

        assertThat(saved()).hasSize(1);
    }

    // Limits

    @ParameterizedTest
    @CsvSource({"report-hour, 20, 1", "report-day, 50, 24"})
    void oneNetworkCanSend20ReportsInOneHourAnd50InOneDay(String name, int times, int hours) throws Exception {
        String link = linkOf(createLink());

        useUp(new RateLimit(name, times, Duration.ofHours(hours)));

        report(link).andExpect(status().isTooManyRequests());
        assertThat(saved()).isEmpty();
    }

    /** Otherwise the form would be a way around the limit of the visitor pages. */
    @Test
    void nobodyCanGuessLinksHere() throws Exception {
        String link = linkOf(createLink());
        useUp(new RateLimit("unknown-link", 100, Duration.ofMinutes(10)));

        report(link).andExpect(status().isTooManyRequests());
    }

    // The job

    @Test
    void theJobDeletesReportsAfterOneYear() throws Exception {
        String link = linkOf(createLink());
        report(link);
        jdbc.sql("UPDATE content_reports SET created_at = now() - interval '366 days', details = 'old'")
                .update();
        report(link);

        cleanup.deleteOldReports();

        assertThat(saved()).singleElement().satisfies(row -> assertThat(row).containsEntry("details", null));
    }

    /** With everything that the admin decided. */
    @Test
    void theJobDeletesACaseWithItsLastReport() throws Exception {
        report(linkOf(createLink()));
        jdbc.sql("""
                        INSERT INTO report_decisions (id, case_id, decision, admin_id, created_at)
                        SELECT uuidv7(), id, 'NOTHING_WRONG', uuidv4(), now() FROM report_cases
                        """).update();
        jdbc.sql("UPDATE content_reports SET created_at = now() - interval '366 days'")
                .update();
        jdbc.sql("UPDATE report_cases SET last_report_at = now() - interval '366 days'")
                .update();

        cleanup.deleteOldReports();

        assertThat(count("report_cases")).isZero();
        assertThat(count("report_decisions")).isZero();
    }

    /** Two people can press the button in the same moment. */
    @Test
    void manyReportsAtOnceAreOneCase() throws Exception {
        String link = linkOf(createLink());

        try (var people = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 8; i++) {
                people.submit(() -> report(link).andExpect(status().isCreated()));
            }
        }

        assertThat(count("report_cases")).isEqualTo(1);
        assertThat(count("content_reports")).isEqualTo(8);
    }

    @Test
    void theJobRunsAutomatically() {
        assertThat(scheduledTasks.getScheduledTasks())
                .anyMatch(task -> task.toString().contains("ReportCleanup.deleteOldReports"));
    }

    // Helpers

    private UUID createLink() throws Exception {
        var answer = mvc.perform(post("/api/v1/links")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("targetUrl", WEBSITE))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(answer, "$.id"));
    }

    private String linkOf(UUID itemId) {
        return jdbc.sql("SELECT '/s/' || code FROM shared_items WHERE id = ?")
                .param(itemId)
                .query(String.class)
                .single();
    }

    /** Only the rules, because a report does not need the content. */
    private SharedItem share(SharedItemKind kind) {
        return transaction.execute(_ -> sharing.share(asha.id(), kind, null, NO_RULES));
    }

    private ResultActions report(String link) throws Exception {
        return report(Map.of("link", link, "reason", "HARMFUL"));
    }

    /** Without a login. */
    private ResultActions report(Map<String, Object> report) throws Exception {
        return mvc.perform(post("/api/v1/content-reports")
                .with(csrf().asHeader())
                .with(request -> {
                    request.setRemoteAddr(visitor);

                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(report)));
    }

    private List<Map<String, Object>> saved() {
        return jdbc.sql("""
                        SELECT r.*, c.shared_item_id, c.item_owner_id, c.item_kind, c.link AS case_link
                        FROM content_reports r JOIN report_cases c ON c.id = r.case_id
                        """).query().listOfRows();
    }

    private int count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Integer.class).single();
    }

    private void useUp(RateLimit limit) {
        while (rateLimiter.tryOnce(limit, visitor)) {
            // Until there are no tries left.
        }
    }
}
