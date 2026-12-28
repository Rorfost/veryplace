package com.veryplace.admin.internal.history;

import static com.veryplace.account.TestUsers.PASSWORD;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.IllegalTransactionStateException;
import tools.jackson.databind.json.JsonMapper;

/** {@link com.veryplace.ownership.OwnershipTests} checks that only the admin reaches this address. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestAdmin.class})
@SpringBootTest
@AutoConfigureMockMvc
class AdminHistoryTests {

    private static final String ADDRESS = "/api/v1/admin/actions";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    @Autowired
    AdminHistory history;

    TestUser admin;
    TestUser asha;

    @BeforeEach
    void openArea() throws Exception {
        // Other tests leave entries.
        jdbc.sql("DELETE FROM admin_actions").update();

        admin = admins.createAndOpenArea();
        asha = users.createAndLogIn();
    }

    @Test
    void saysWhoDidWhatWhenAndWhy() throws Exception {
        act(asha, Map.of("action", "BLOCK", "reason", "SPAM", "note", "300 links", "currentPassword", PASSWORD));

        list("CHANGES")
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].kind").value("USER_BLOCKED"))
                .andExpect(jsonPath("$.items[0].admin.id").value(admin.id().toString()))
                .andExpect(jsonPath("$.items[0].user.id").value(asha.id().toString()))
                .andExpect(jsonPath("$.items[0].user.status").value("BLOCKED"))
                .andExpect(jsonPath("$.items[0].reason").value("SPAM"))
                .andExpect(jsonPath("$.items[0].note").value("300 links"))
                .andExpect(jsonPath("$.items[0].username", nullValue()))
                .andExpect(jsonPath("$.items[0].reportCaseId", nullValue()))
                .andExpect(jsonPath("$.items[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.nextCursor", nullValue()))
                .andExpect(content().string(not(containsString(PASSWORD))));
    }

    @Test
    void showsTheNewestFirstAndOnlyOneUser() throws Exception {
        TestUser ravi = users.createAndLogIn();
        act(asha, Map.of("action", "SEND_PASSWORD_RESET"));
        act(ravi, Map.of("action", "LOG_OUT_EVERYWHERE"));
        act(asha, Map.of("action", "LOG_OUT_EVERYWHERE"));

        list("CHANGES")
                .andExpect(jsonPath(
                        "$.items[*].user.id",
                        contains(
                                asha.id().toString(),
                                ravi.id().toString(),
                                asha.id().toString())));
        list("CHANGES&userId=" + asha.id())
                .andExpect(jsonPath("$.items[*].kind", contains("ALL_DEVICES_LOGGED_OUT", "PASSWORD_RESET_SENT")));
        list("CHANGES&userId=" + UUID.randomUUID()).andExpect(jsonPath("$.items", empty()));
    }

    // Who looked

    /** The page loads again and again, for example after each action. */
    @Test
    void savesOneVisitOnlyOnce() throws Exception {
        show(asha.id());
        show(asha.id());
        list("VIEWS").andExpect(jsonPath("$.items[*].kind", contains("USER_OPENED")));
        list("CHANGES").andExpect(jsonPath("$.items", empty()));

        timePasses(Duration.ofMinutes(61));
        show(asha.id());
        list("VIEWS&userId=" + asha.id()).andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void doesNotSaveTheOwnPageOrAnUnknownUser() throws Exception {
        show(admin.id());
        show(UUID.randomUUID());

        list("VIEWS").andExpect(jsonPath("$.items", empty()));
    }

    // Reports

    @Test
    void savesTheDecisionAboutAReport() throws Exception {
        UUID caseId = reportALink();

        decide(caseId, Map.of("decision", "TURNED_OFF", "reason", "PHISHING"));
        decide(caseId, Map.of("decision", "TURNED_ON"));

        list("CHANGES&userId=" + asha.id())
                .andExpect(jsonPath("$.items[*].kind", contains("ITEM_TURNED_ON", "ITEM_TURNED_OFF")))
                .andExpect(jsonPath("$.items[1].reason").value("PHISHING"))
                .andExpect(jsonPath("$.items[1].reportCaseId").value(caseId.toString()));
    }

    @Test
    void savesAReportThatWasFine() throws Exception {
        UUID caseId = reportALink();

        decide(caseId, Map.of("decision", "NOTHING_WRONG"));

        list("CHANGES").andExpect(jsonPath("$.items[*].kind", contains("REPORT_CLOSED")));
    }

    // Long lists and old entries

    @Test
    void showsLongListsInPages() throws Exception {
        for (int i = 1; i <= 21; i++) {
            insertAction("ALL_DEVICES_LOGGED_OUT");
        }

        String firstPage = list("CHANGES")
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> seen = JsonPath.read(firstPage, "$.items[*].id");
        list("CHANGES&cursor=" + JsonPath.read(firstPage, "$.nextCursor"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id", not(in(seen))))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    /** The entry must stay when the account is removed for good. */
    @Test
    void anEntryStaysWithoutItsAccount() throws Exception {
        act(asha, Map.of("action", "LOG_OUT_EVERYWHERE"));
        jdbc.sql("UPDATE admin_actions SET account_id = ?")
                .param(UUID.randomUUID())
                .update();

        list("CHANGES").andExpect(jsonPath("$.items", hasSize(1))).andExpect(jsonPath("$.items[0].user", nullValue()));
    }

    @Test
    void anEntryGoesAwayAfterOneYear() throws Exception {
        act(asha, Map.of("action", "LOG_OUT_EVERYWHERE"));

        timePasses(Duration.ofDays(364));
        history.deleteOld();
        list("CHANGES").andExpect(jsonPath("$.items", hasSize(1)));

        timePasses(Duration.ofDays(2));
        history.deleteOld();
        list("CHANGES").andExpect(jsonPath("$.items", empty()));
    }

    // Nobody can change it

    @Test
    void thereIsNoAddressToChangeIt() throws Exception {
        act(asha, Map.of("action", "LOG_OUT_EVERYWHERE"));
        String id = JsonPath.read(list("CHANGES").andReturn().getResponse().getContentAsString(), "$.items[0].id");

        for (HttpMethod method : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE)) {
            for (String address : List.of(ADDRESS, ADDRESS + "/" + id)) {
                mvc.perform(request(method, address).with(admin).with(csrf().asHeader()))
                        .andExpect(status().is4xxClientError());
            }
        }

        list("CHANGES").andExpect(jsonPath("$.items", hasSize(1)));
    }

    /** Otherwise an action could be saved without its entry. */
    @Test
    void savesOnlyTogetherWithTheChange() {
        AdminAction action =
                AdminAction.aboutUser(admin.id(), AdminActionKind.USER_BLOCKED, asha.id(), null, null, null);

        assertThatThrownBy(() -> history.record(action)).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void refusesAnUnknownGroup() throws Exception {
        list("EVERYTHING").andExpect(status().isBadRequest());
        mvc.perform(get(ADDRESS).with(admin)).andExpect(status().isBadRequest());
    }

    private void act(TestUser user, Map<String, String> action) throws Exception {
        send("/api/v1/admin/users/" + user.id() + "/actions", action).andExpect(status().isCreated());
    }

    private void decide(UUID caseId, Map<String, String> decision) throws Exception {
        send("/api/v1/admin/report-cases/" + caseId + "/decisions", decision).andExpect(status().isCreated());
    }

    private ResultActions send(String address, Map<String, String> body) throws Exception {
        return mvc.perform(post(address)
                .with(admin)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions list(String group) throws Exception {
        return mvc.perform(get(ADDRESS + "?group=" + group).with(admin));
    }

    private void show(UUID userId) throws Exception {
        mvc.perform(get("/api/v1/admin/users/" + userId).with(admin));
    }

    /** Somebody reports a link of Asha. */
    private UUID reportALink() throws Exception {
        String shortUrl = JsonPath.read(
                mvc.perform(post("/api/v1/links")
                                .with(asha)
                                .with(csrf().asHeader())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"targetUrl\": \"https://example.com\"}"))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.shortUrl");

        String link = "/s/" + shortUrl.split("/s/")[1];
        mvc.perform(post("/api/v1/content-reports")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("link", link, "reason", "PHISHING"))))
                .andExpect(status().is2xxSuccessful());

        return jdbc.sql("SELECT id FROM report_cases WHERE item_owner_id = ?")
                .param(asha.id())
                .query(UUID.class)
                .single();
    }

    private void insertAction(String kind) {
        jdbc.sql("""
                        INSERT INTO admin_actions (id, admin_id, account_id, kind, created_at)
                        VALUES (uuidv7(), ?, ?, ?, now())
                        """).params(admin.id(), asha.id(), kind).update();
    }

    private void timePasses(Duration time) {
        jdbc.sql("UPDATE admin_actions SET created_at = created_at - make_interval(secs => ?)")
                .param(time.toSeconds())
                .update();
    }
}
