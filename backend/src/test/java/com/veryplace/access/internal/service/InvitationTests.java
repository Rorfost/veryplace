package com.veryplace.access.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TestPictures;
import com.veryplace.email.EmailMessage;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.awt.Color;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** From an invitation until the person opens the thing. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class InvitationTests {

    private static final String SHARED = "/api/v1/shared-with-me";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    OldInvitations oldInvitations;

    @Autowired
    RateLimiter rateLimiter;

    TestUser asha;
    TestUser ravi;
    String trip;
    String access;

    @BeforeEach
    void createUsers() throws Exception {
        // All tests together would reach the limit for all users.
        jdbc.sql("DELETE FROM rate_limits").update();
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        trip = collections.create(asha, "Secret party");
        access = "/api/v1/access/COLLECTION/" + trip;
    }

    // The same answer for everybody

    @Test
    void theOwnerNeverLearnsIfAnEmailHasAnAccount() throws Exception {
        String stranger = UUID.randomUUID() + "@example.com";

        invite(ravi.email()).andExpect(status().isNoContent());
        invite(stranger).andExpect(status().isNoContent());

        mvc.perform(get(access).with(asha))
                .andExpect(jsonPath("$.people[*].email", contains(ravi.email(), stranger)))
                .andExpect(jsonPath("$.people[0].person", nullValue()))
                .andExpect(jsonPath("$.people[1].person", nullValue()));
        assertThat(emailTo(ravi.email()).paragraphs())
                .isEqualTo(emailTo(stranger).paragraphs());

        // Also not when Ravi says no to it.
        mvc.perform(delete(SHARED + "/" + firstShared(ravi)).with(ravi)).andExpect(status().isNoContent());
        mvc.perform(get(access).with(asha)).andExpect(jsonPath("$.people[*].email", contains(ravi.email(), stranger)));
    }

    @Test
    void theEmailHasNoWordOfTheOwner() throws Exception {
        invite(ravi.email());

        EmailMessage email = emailTo(ravi.email());
        assertThat(email.subject() + email.paragraphs())
                .contains("shares a collection with you")
                .doesNotContain("party", "Test user");
        assertThat(email.button().address()).endsWith("/shared");
    }

    // The way to the account

    @Test
    void openingTheThingTurnsTheEmailIntoAPerson() throws Exception {
        invite(ravi.email().toUpperCase());

        mvc.perform(get(SHARED + "/new").with(ravi))
                .andExpect(jsonPath("$.count").value(1));
        collections.open(ravi, trip).andExpect(status().isOk());

        await().untilAsserted(() -> mvc.perform(get(access).with(asha))
                .andExpect(jsonPath("$.people.length()").value(1))
                .andExpect(jsonPath("$.people[0].person.name").value("Test user"))
                .andExpect(jsonPath("$.people[0].email", nullValue())));
        mvc.perform(get(SHARED + "/new").with(ravi))
                .andExpect(jsonPath("$.count").value(0));
        assertThat(jdbc.sql("SELECT count(*) FROM access_people WHERE email = ?")
                        .param(ravi.email())
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void onlyTheSameEmailOpensTheThing() throws Exception {
        invite(UUID.randomUUID() + "@example.com");

        collections.open(ravi, trip).andExpect(status().isNotFound());
    }

    @Test
    void anEmailWithoutAnAccountIsForgottenAfterThirtyDays() throws Exception {
        invite(ravi.email());
        jdbc.sql("UPDATE access_people SET given_at = now() - INTERVAL '31 days' WHERE email = ?")
                .param(ravi.email())
                .update();

        oldInvitations.deleteOld();

        mvc.perform(get(access).with(asha)).andExpect(jsonPath("$.people", empty()));
        collections.open(ravi, trip).andExpect(status().isNotFound());
    }

    // Limits

    @Test
    void nobodyGetsASecondEmailFromTheSamePerson() throws Exception {
        invite(ravi.email());
        emailTo(ravi.email());
        String other = collections.create(asha, "Work");

        add("/api/v1/access/COLLECTION/" + other, "email", ravi.email()).andExpect(status().isNoContent());

        await().pollDelay(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(ravi.email())).hasSize(1));
        mvc.perform(get(SHARED).with(ravi))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void aNewAccountCanInviteFivePeopleADay() throws Exception {
        for (int i = 0; i < 5; i++) {
            invite(UUID.randomUUID() + "@example.com").andExpect(status().isNoContent());
        }

        invite(ravi.email())
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));

        jdbc.sql("UPDATE accounts SET created_at = now() - INTERVAL '8 days' WHERE id = ?")
                .param(asha.id())
                .update();
        invite(ravi.email()).andExpect(status().isNoContent());
    }

    /** The same email service sends the links for a new password. */
    @Test
    void allUsersTogetherHaveALimit() throws Exception {
        var all = new RateLimit("invitation-all", 100, Duration.ofDays(1));

        while (rateLimiter.tryOnce(all, "all")) {
            // Until nothing is left.
        }

        invite(ravi.email()).andExpect(status().isTooManyRequests());
        jdbc.sql("DELETE FROM rate_limits").update();
    }

    @Test
    void refusesWhatIsNotOnePerson() throws Exception {
        for (String body : List.of(
                "{\"right\": \"VIEW\"}",
                "{\"username\": \"ravi\", \"email\": \"ravi@example.com\", \"right\": \"VIEW\"}",
                "{\"email\": \"ravi\", \"right\": \"VIEW\"}")) {
            mvc.perform(post(access + "/people")
                            .with(asha)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        }

        invite(asha.email())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("OWN_ACCESS"));
    }

    // Remove, undo and block

    @Test
    void theOwnerCanUndoARemovedPerson() throws Exception {
        invite(ravi.email());
        String person = access + "/people/" + JsonPath.read(read(asha, access), "$.people[0].id");

        mvc.perform(delete(person).with(asha)).andExpect(status().isNoContent());
        collections.open(ravi, trip).andExpect(status().isNotFound());

        // Ravi cannot bring back what the owner ended.
        mvc.perform(post(SHARED + "/" + person.substring(person.lastIndexOf('/') + 1) + "/restore")
                        .with(ravi))
                .andExpect(status().isNoContent());
        collections.open(ravi, trip).andExpect(status().isNotFound());

        mvc.perform(post(person + "/restore").with(asha)).andExpect(status().isNoContent());
        collections.open(ravi, trip).andExpect(status().isOk());
    }

    @Test
    void aPersonCanLeaveAndComeBack() throws Exception {
        invite(ravi.email());
        String mine = SHARED + "/" + firstShared(ravi);

        mvc.perform(delete(mine).with(ravi)).andExpect(status().isNoContent());
        collections.open(ravi, trip).andExpect(status().isNotFound());
        mvc.perform(get(SHARED).with(ravi)).andExpect(jsonPath("$.items", empty()));

        mvc.perform(post(mine + "/restore").with(ravi)).andExpect(status().isNoContent());
        collections.open(ravi, trip).andExpect(status().isOk());
    }

    @Test
    void aBlockedPersonReachesNobody() throws Exception {
        invite(ravi.email());
        emailTo(ravi.email());

        mvc.perform(post(SHARED + "/" + firstShared(ravi) + "/block").with(ravi))
                .andExpect(status().isNoContent());
        collections.open(ravi, trip).andExpect(status().isNotFound());
        mvc.perform(get(SHARED).with(ravi)).andExpect(jsonPath("$.items", empty()));

        // The owner notices nothing.
        String other = collections.create(asha, "Work");
        add("/api/v1/access/COLLECTION/" + other, "email", ravi.email()).andExpect(status().isNoContent());
        mvc.perform(get(SHARED).with(ravi)).andExpect(jsonPath("$.items", empty()));
        mvc.perform(get(access).with(asha))
                .andExpect(jsonPath("$.people.length()").value(1));

        String blocked = "/api/v1/blocked-people";
        mvc.perform(get(blocked).with(ravi))
                .andExpect(jsonPath("$.people[0].person.name").value("Test user"));
        mvc.perform(delete(blocked + "/" + JsonPath.read(read(ravi, blocked), "$.people[0].id"))
                        .with(ravi))
                .andExpect(status().isNoContent());
        mvc.perform(get(SHARED).with(ravi))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    // Photos

    @Test
    void onlyPeopleWhoShareSomethingSeeThePhoto() throws Exception {
        TestUser maya = users.createAndLogIn();
        String photo = givePhoto(asha);

        mvc.perform(get(photo).with(ravi)).andExpect(status().isNotFound());

        invite(ravi.email());
        mvc.perform(get(photo).with(ravi)).andExpect(status().isOk());
        mvc.perform(get(photo).with(maya)).andExpect(status().isNotFound());
    }

    /** Returns its address. */
    private String givePhoto(TestUser user) throws Exception {
        byte[] picture = TestPictures.draw("png", 64, 64, Color.BLUE);
        String answer = mvc.perform(multipart("/api/v1/accounts/me/photo")
                        .file(new MockMultipartFile("file", "me.png", "image/png", picture))
                        .with(user))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(answer, "$.url");
    }

    private ResultActions invite(String email) throws Exception {
        return add(access, "email", email);
    }

    private ResultActions add(String thing, String field, String value) throws Exception {
        return mvc.perform(post(thing + "/people")
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"%s\": \"%s\", \"right\": \"EDIT\"}".formatted(field, value)));
    }

    private String firstShared(TestUser user) throws Exception {
        return JsonPath.read(read(user, SHARED), "$.items[0].id");
    }

    private String read(TestUser user, String address) throws Exception {
        return mvc.perform(get(address).with(user)).andReturn().getResponse().getContentAsString();
    }

    private EmailMessage emailTo(String address) {
        await().untilAsserted(() -> assertThat(emails.sentTo(address)).hasSize(1));

        return emails.sentTo(address).getFirst();
    }
}
