package com.veryplace.admin.internal.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** {@link com.veryplace.ownership.OwnershipTests} checks that only the admin reaches these addresses. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestAdmin.class})
@SpringBootTest
@AutoConfigureMockMvc
class ReportCaseControllerTests {

    private static final String ADDRESS = "/api/v1/admin/report-cases";
    private static final String WEBSITE = "https://example.com/win-a-prize?id=7";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    @Autowired
    SharingService sharing;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    /** Shares the things that other people report. */
    TestUser asha;

    TestUser admin;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbc.sql("DELETE FROM report_cases").update();

        asha = users.createAndLogIn();
        admin = admins.createAndOpenArea();
    }

    // The list

    @Test
    void allReportsAboutOneLinkAreOneCase() throws Exception {
        UUID link = createLink(WEBSITE);
        report(link, "SPAM");
        report(link, "PHISHING");
        report(link, "PHISHING");

        list("NEW")
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].kind").value("LINK"))
                .andExpect(jsonPath("$.items[0].link").value(pathOf(link)))
                .andExpect(jsonPath("$.items[0].status").value("NEW"))
                .andExpect(jsonPath("$.items[0].reasons[*].reason", contains("PHISHING", "SPAM")))
                .andExpect(jsonPath("$.items[0].reasons[*].reports", contains(2, 1)))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    @Test
    void theCaseWithTheNewestReportIsFirst() throws Exception {
        UUID first = createLink(WEBSITE);
        UUID second = createLink(WEBSITE);
        report(first, "SPAM");
        report(second, "SPAM");
        report(first, "SPAM");

        list("NEW").andExpect(jsonPath("$.items[*].link", contains(pathOf(first), pathOf(second))));
    }

    @Test
    void aLongListComesInPages() throws Exception {
        // Two at the same moment, so the time alone cannot decide where a page ends.
        jdbc.sql("""
                        INSERT INTO report_cases (id, shared_item_id, item_kind, link, status, last_report_at)
                        SELECT uuidv7(), uuidv4(), 'LINK', '/s/link' || n, 'NEW', now() - (n / 2) * interval '1 hour'
                        FROM generate_series(1, 45) n
                        """).update();

        var found = new ArrayList<String>();
        String cursor = "";

        for (int size : List.of(20, 20, 5)) {
            String page = list("NEW" + cursor)
                    .andExpect(jsonPath("$.items", hasSize(size)))
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            found.addAll(JsonPath.read(page, "$.items[*].link"));
            cursor = "&cursor=" + JsonPath.read(page, "$.nextCursor");
        }

        assertThat(found).hasSize(45).doesNotHaveDuplicates();
        assertThat(cursor).isEqualTo("&cursor=null");
    }

    @ParameterizedTest
    @ValueSource(strings = {"?status=OLD", "?status=NEW&cursor=abc"})
    void refusesAWrongFilter(String filter) throws Exception {
        send(get(ADDRESS + filter))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    // One case

    @Test
    void showsTheWebsiteAtTheReportAndNow() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "PHISHING");
        changeTarget(link, "https://harmless.example");
        report(link, "SPAM");

        show(caseId)
                .andExpect(jsonPath("$.reportedWebsites", contains("https://harmless.example", WEBSITE)))
                .andExpect(jsonPath("$.item.website").value("https://harmless.example"))
                .andExpect(jsonPath("$.item.path").value(pathOf(link)))
                .andExpect(jsonPath("$.item.status").value("ACTIVE"))
                .andExpect(jsonPath("$.item.blockReason", nullValue()))
                .andExpect(jsonPath("$.item.hasPassword").value(false))
                .andExpect(jsonPath("$.decisions", empty()))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_OFF", "NOTHING_WRONG")));
    }

    /** The admin sees only what every visitor can see. */
    @Test
    void hidesTheWebsiteOfALinkWithAPassword() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "PHISHING");
        changeTarget(link, "https://private.example/family");
        sharing.change(asha.id(), link, new RuleChanges(null, null, Optional.of("a long password"), null, null));

        String answer = show(caseId)
                .andExpect(jsonPath("$.item.hasPassword").value(true))
                .andExpect(jsonPath("$.item.website", nullValue()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(answer).doesNotContain("private.example").contains("example.com/win-a-prize");
    }

    @Test
    void neverShowsTheContentOfAText() throws Exception {
        String text = send(post("/api/v1/texts"), asha, Map.of("content", "My diary", "title", "Dear me"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        UUID caseId = report(UUID.fromString(JsonPath.read(text, "$.id")), "HARMFUL");

        String answer = show(caseId)
                .andExpect(jsonPath("$.reportCase.kind").value("TEXT"))
                .andExpect(jsonPath("$.item.website", nullValue()))
                .andExpect(jsonPath("$.reportedWebsites", empty()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(answer).doesNotContain("diary").doesNotContain("Dear me");
    }

    @Test
    void showsWhoSharedIt() throws Exception {
        UUID caseId = report(createLink(WEBSITE), "SPAM");
        show(caseId)
                .andExpect(jsonPath("$.owner.id").value(asha.id().toString()))
                .andExpect(jsonPath("$.owner.username", nullValue()))
                .andExpect(jsonPath("$.owner.status").value("ACTIVE"));

        String username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, asha.id())
                .update();
        show(caseId).andExpect(jsonPath("$.owner.username").value(username));

        for (String state : List.of("blocked_at = now(), block_reason = 'SPAM'", "deleted_at = now()")) {
            jdbc.sql("UPDATE accounts SET " + state + " WHERE id = ?")
                    .param(asha.id())
                    .update();

            // Nobody can open it now.
            show(caseId)
                    .andExpect(jsonPath("$.owner.username").value(username))
                    .andExpect(jsonPath("$.owner.status").value(state.startsWith("blocked") ? "BLOCKED" : "DELETED"))
                    .andExpect(jsonPath("$.item.status").value("TURNED_OFF"));
        }
    }

    @Test
    void somethingFromAGuestGetsAnOwnerLater() throws Exception {
        UUID link = createLink(WEBSITE);
        jdbc.sql("""
                        UPDATE shared_items
                        SET account_id = NULL, guest_key_hash = '\\x01', expires_at = now() + interval '30 days'
                        WHERE id = ?
                        """).param(link).update();
        UUID caseId = report(link, "SPAM");
        show(caseId).andExpect(jsonPath("$.owner", nullValue()));

        jdbc.sql("UPDATE shared_items SET account_id = ?, guest_key_hash = NULL WHERE id = ?")
                .params(asha.id(), link)
                .update();

        show(caseId).andExpect(jsonPath("$.owner.id").value(asha.id().toString()));
    }

    @Test
    void showsTheReportsOfOneCaseInPages() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");
        report(createLink(WEBSITE), "HARMFUL");
        jdbc.sql("""
                        INSERT INTO content_reports (id, case_id, link, reason, created_at)
                        SELECT uuidv7(), ?, '/s/other', 'SPAM', now() FROM generate_series(1, 20)
                        """).param(caseId).update();
        report(Map.of(
                "link",
                pathOf(link),
                "reason",
                "PHISHING",
                "details",
                "It asks for my PIN.",
                "email",
                "a@example.com"));

        String first = send(get(ADDRESS + "/{caseId}/reports", caseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andExpect(jsonPath("$.items[0].reason").value("PHISHING"))
                .andExpect(jsonPath("$.items[0].details").value("It asks for my PIN."))
                .andExpect(jsonPath("$.items[0].email").value("a@example.com"))
                .andExpect(jsonPath("$.items[0].link").value(pathOf(link)))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String cursor = JsonPath.read(first, "$.nextCursor");

        send(get(ADDRESS + "/{caseId}/reports?cursor=" + cursor, caseId))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[1].reason").value("SPAM"))
                .andExpect(jsonPath("$.items[1].email", nullValue()))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    // In progress

    @Test
    void theAdminCanWorkOnACaseAndStopAgain() throws Exception {
        UUID caseId = report(createLink(WEBSITE), "SPAM");

        changeProgress(caseId, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportCase.status").value("IN_PROGRESS"));
        list("NEW").andExpect(jsonPath("$.items", empty()));
        list("IN_PROGRESS").andExpect(jsonPath("$.items", hasSize(1)));

        changeProgress(caseId, false).andExpect(jsonPath("$.reportCase.status").value("NEW"));
    }

    @Test
    void aNewReportDoesNotStopTheWork() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");
        changeProgress(caseId, true);

        report(link, "SPAM");

        show(caseId).andExpect(jsonPath("$.reportCase.status").value("IN_PROGRESS"));
    }

    // Decisions

    @ParameterizedTest
    @ValueSource(strings = {"SPAM", "PHISHING", "HARMFUL"})
    void turnsTheLinkOff(String reason) throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "OTHER");

        decide(caseId, "TURNED_OFF", reason)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportCase.status").value("RESOLVED"))
                .andExpect(jsonPath("$.item.status").value("BLOCKED"))
                .andExpect(jsonPath("$.item.blockReason").value(reason))
                .andExpect(jsonPath("$.decisions", hasSize(1)))
                .andExpect(jsonPath("$.decisions[0].decision").value("TURNED_OFF"))
                .andExpect(jsonPath("$.decisions[0].reason").value(reason))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_ON")));

        open(link).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_BLOCKED"));
        assertThat(jdbc.sql("SELECT admin_id FROM report_decisions")
                        .query(UUID.class)
                        .single())
                .isEqualTo(admin.id());
    }

    @ParameterizedTest
    @EnumSource(SharedItemKind.class)
    void everyKindCanBeTurnedOff(SharedItemKind kind) throws Exception {
        UUID item = kind == SharedItemKind.LINK ? createLink(WEBSITE) : share(kind);
        UUID caseId = report(item, "SPAM");

        decide(caseId, "TURNED_OFF", "SPAM").andExpect(status().isCreated());

        assertThat(sharing.find(asha.id(), item).status()).isEqualTo(SharedItemStatus.BLOCKED);
    }

    @Test
    void aMistakeCanBeUndone() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");
        decide(caseId, "TURNED_OFF", "SPAM");

        decide(caseId, "TURNED_ON", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportCase.status").value("RESOLVED"))
                .andExpect(jsonPath("$.item.status").value("ACTIVE"))
                .andExpect(jsonPath("$.decisions[*].decision", contains("TURNED_ON", "TURNED_OFF")))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_OFF")));

        open(link).andExpect(status().isOk());
    }

    @Test
    void aNewReportOpensACaseAgainAndTheOldDecisionStays() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");
        decide(caseId, "NOTHING_WRONG", null)
                .andExpect(jsonPath("$.item.status").value("ACTIVE"))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_OFF")));
        list("NEW").andExpect(jsonPath("$.items", empty()));

        assertThat(report(link, "PHISHING")).isEqualTo(caseId);

        show(caseId)
                .andExpect(jsonPath("$.reportCase.status").value("NEW"))
                .andExpect(jsonPath("$.decisions[*].decision", contains("NOTHING_WRONG")))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_OFF", "NOTHING_WRONG")));
    }

    @Test
    void theAdminCanCloseTheCaseOfADeletedLink() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");
        sharing.delete(asha.id(), link);

        show(caseId)
                .andExpect(jsonPath("$.item", nullValue()))
                .andExpect(jsonPath("$.owner.id").value(asha.id().toString()))
                .andExpect(jsonPath("$.reportedWebsites", contains(WEBSITE)))
                .andExpect(jsonPath("$.possibleDecisions", contains("ITEM_GONE")));
        decide(caseId, "ITEM_GONE", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportCase.status").value("RESOLVED"))
                .andExpect(jsonPath("$.possibleDecisions", empty()));
    }

    /** The automatic check would remove its own block again, so the block of a person must take its place. */
    @Test
    void theAdminCanTakeThePlaceOfTheAutomaticCheck() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "PHISHING");
        sharing.blockWhileDangerous(link, true);

        show(caseId).andExpect(jsonPath("$.possibleDecisions", contains("TURNED_OFF")));
        decide(caseId, "TURNED_ON", null).andExpect(status().isConflict());
        decide(caseId, "TURNED_OFF", "PHISHING").andExpect(status().isCreated());

        sharing.blockWhileDangerous(link, false);
        assertThat(sharing.find(asha.id(), link).status()).isEqualTo(SharedItemStatus.BLOCKED);
    }

    // What is not possible

    @ParameterizedTest
    @CsvSource({"TURNED_OFF,", "TURNED_OFF, DANGEROUS_WEBSITE", "NOTHING_WRONG, SPAM"})
    void aDecisionNeedsTheRightReason(String decision, String reason) throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");

        decide(caseId, decision, reason)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BLOCK_REASON_NEEDED"));

        assertThat(sharing.find(asha.id(), link).status()).isEqualTo(SharedItemStatus.ACTIVE);
    }

    @Test
    void anOldPageCannotDecideASecondTime() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");
        decide(caseId, "TURNED_OFF", "SPAM");

        for (String decision : List.of("NOTHING_WRONG", "ITEM_GONE")) {
            decide(caseId, decision, null)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("REPORT_CASE_CHANGED"));
        }
        decide(caseId, "TURNED_OFF", "HARMFUL").andExpect(status().isConflict());
        changeProgress(caseId, true).andExpect(status().isConflict());

        assertThat(sharing.find(asha.id(), link).blockReason()).isEqualTo(BlockReason.SPAM);
    }

    @Test
    void saysWhenTheCaseIsGone() throws Exception {
        UUID unknown = UUID.randomUUID();

        for (ResultActions answer : List.of(
                show(unknown),
                send(get(ADDRESS + "/{caseId}/reports", unknown)),
                changeProgress(unknown, true),
                decide(unknown, "NOTHING_WRONG", null))) {
            answer.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("REPORT_CASE_NOT_FOUND"));
        }
    }

    /** Otherwise a report that arrives during the decision would open the case again, and the link is already off. */
    @Test
    void aReportWaitsForTheDecision() throws Exception {
        UUID link = createLink(WEBSITE);
        UUID caseId = report(link, "SPAM");
        String path = pathOf(link);

        CompletableFuture<Integer> late = transaction.execute(_ -> {
            jdbc.sql("SELECT 1 FROM report_cases WHERE id = ? FOR UPDATE")
                    .param(caseId)
                    .query()
                    .singleRow();
            CompletableFuture<Integer> report = CompletableFuture.supplyAsync(() -> tryToReport(path));

            assertThat(waitFor(report)).isFalse();
            sharing.block(link, BlockReason.SPAM);
            jdbc.sql("UPDATE report_cases SET status = 'RESOLVED' WHERE id = ?")
                    .param(caseId)
                    .update();

            return report;
        });

        assertThat(late.get(10, TimeUnit.SECONDS)).isEqualTo(410);
        list("NEW").andExpect(jsonPath("$.items", empty()));
    }

    // Helpers

    private static boolean waitFor(CompletableFuture<?> work) {
        try {
            work.get(500, TimeUnit.MILLISECONDS);

            return true;
        } catch (TimeoutException _) {
            return false;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private int tryToReport(String link) {
        try {
            return sendReport(Map.of("link", link, "reason", "SPAM"))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private UUID createLink(String website) throws Exception {
        String answer = send(post("/api/v1/links"), asha, Map.of("targetUrl", website))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(answer, "$.id"));
    }

    private void changeTarget(UUID link, String website) throws Exception {
        send(patch("/api/v1/links/{linkId}", link), asha, Map.of("targetUrl", website))
                .andExpect(status().isOk());
    }

    /** Only the rules, because a report does not need the content. */
    private UUID share(SharedItemKind kind) {
        return transaction.execute(_ -> sharing.share(asha.id(), kind, null, new AccessRules(null, null, null))
                .id());
    }

    private String pathOf(UUID itemId) {
        return jdbc.sql("SELECT '/s/' || code FROM shared_items WHERE id = ?")
                .param(itemId)
                .query(String.class)
                .single();
    }

    /** Returns the ID of the case. */
    private UUID report(UUID itemId, String reason) throws Exception {
        report(Map.of("link", pathOf(itemId), "reason", reason, "details", "Look at it."));

        return jdbc.sql("SELECT id FROM report_cases WHERE shared_item_id = ?")
                .param(itemId)
                .query(UUID.class)
                .single();
    }

    private void report(Map<String, String> report) throws Exception {
        sendReport(report).andExpect(status().isCreated()).andExpect(content().string(""));
    }

    /** Without a login. */
    private ResultActions sendReport(Map<String, String> report) throws Exception {
        return mvc.perform(post("/api/v1/content-reports")
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(report)));
    }

    /** As a visitor. */
    private ResultActions open(UUID itemId) throws Exception {
        return mvc.perform(
                post("/api/v1/shared-items/{code}/opens", pathOf(itemId).substring(3))
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"));
    }

    private ResultActions list(String status) throws Exception {
        return send(get(ADDRESS + "?status=" + status)).andExpect(status().isOk());
    }

    private ResultActions show(UUID caseId) throws Exception {
        return send(get(ADDRESS + "/{caseId}", caseId));
    }

    private ResultActions changeProgress(UUID caseId, boolean inProgress) throws Exception {
        return send(patch(ADDRESS + "/{caseId}", caseId), admin, Map.of("inProgress", inProgress));
    }

    private ResultActions decide(UUID caseId, String decision, String reason) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("decision", decision));

        if (reason != null) {
            body.put("reason", reason);
        }

        return send(post(ADDRESS + "/{caseId}/decisions", caseId), admin, body);
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(admin));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, TestUser user, Map<String, ?> body)
            throws Exception {
        return mvc.perform(
                request.with(user).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }
}
