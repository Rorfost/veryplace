package com.veryplace.admin.internal.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.AppTest;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.email.EmailMessage;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** A visitor reports a public profile, and the admin decides about it. */
@AppTest
class ReportedProfileTests {

    private static final String CASES = "/api/v1/admin/report-cases";
    private static final String MINE = "/api/v1/my-profile";

    private final String username =
            "raj_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

    // A new network for each test, because the limits really save their numbers.
    private final String visitor = AccountTestConfiguration.newAddress();

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    JdbcClient jdbc;

    TestUser raj;
    TestUser admin;

    @BeforeEach
    void turnProfileOn() throws Exception {
        jdbc.sql("DELETE FROM report_cases").update();

        raj = users.createAndLogIn();
        admin = admins.createAndOpenArea();
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, raj.id())
                .update();
        send(patch(MINE), raj, "{\"isOn\": true}").andExpect(status().isOk());
    }

    @Test
    void theAdminTurnsAProfileOffAndOn() throws Exception {
        report("/u/" + username).andExpect(status().isCreated());
        report("/u/" + username).andExpect(status().isCreated());

        show().andExpect(jsonPath("$.reportCase.kind").value("PROFILE"))
                .andExpect(jsonPath("$.reportCase.link").value("/u/" + username))
                .andExpect(jsonPath("$.reportCase.reasons[0].reports").value(2))
                .andExpect(jsonPath("$.owner.id").value(raj.id().toString()))
                .andExpect(jsonPath("$.item.path").value("/u/" + username))
                .andExpect(jsonPath("$.possibleDecisions", contains("TURNED_OFF", "NOTHING_WRONG")));

        decide("{\"decision\": \"TURNED_OFF\", \"reason\": \"HARMFUL\"}")
                .andExpect(jsonPath("$.item.status").value("BLOCKED"));
        visit().andExpect(status().isNotFound());

        // The user cannot bring it back, but reads why.
        send(patch(MINE), raj, "{\"isOn\": false}");
        send(patch(MINE), raj, "{\"isOn\": true}")
                .andExpect(jsonPath("$.blockReason").value("HARMFUL"));
        visit().andExpect(status().isNotFound());
        assertThat(String.join(
                        " ", emailWith("We turned off your public profile").paragraphs()))
                .contains("it may be harmful");

        decide("{\"decision\": \"TURNED_ON\"}").andExpect(status().isCreated());
        visit().andExpect(status().isOk());
    }

    /** Otherwise a stranger could find out who has an account. */
    @Test
    void aProfileThatIsOffLooksLikeNoProfile() throws Exception {
        send(patch(MINE), raj, "{\"isOn\": false}");

        for (String link : new String[] {"/u/" + username, "/u/nobody_" + username.substring(4)}) {
            report(link)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }
    }

    private EmailMessage emailWith(String subject) {
        await().until(() -> emails.sentTo(raj.email()).stream()
                .anyMatch(email -> email.subject().equals(subject)));

        return emails.sentTo(raj.email()).stream()
                .filter(email -> email.subject().equals(subject))
                .findFirst()
                .orElseThrow();
    }

    private ResultActions report(String link) throws Exception {
        return mvc.perform(post("/api/v1/content-reports")
                .with(csrf().asHeader())
                .with(request -> {
                    request.setRemoteAddr(visitor);

                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"link\": \"%s\", \"reason\": \"HARMFUL\"}".formatted(link)));
    }

    private ResultActions visit() throws Exception {
        return mvc.perform(get("/api/v1/profiles/" + username));
    }

    private ResultActions show() throws Exception {
        return mvc.perform(get(CASES + "/" + caseId()).with(admin)).andExpect(status().isOk());
    }

    private ResultActions decide(String body) throws Exception {
        return send(post(CASES + "/" + caseId() + "/decisions"), admin, body);
    }

    private UUID caseId() {
        return jdbc.sql("SELECT id FROM report_cases").query(UUID.class).single();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, TestUser user, String body) throws Exception {
        return mvc.perform(
                request.with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
