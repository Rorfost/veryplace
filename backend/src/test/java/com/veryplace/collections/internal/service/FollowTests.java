package com.veryplace.collections.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.email.EmailMessage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** People follow a collection and get at most one email a day about it. */
@AppTest
class FollowTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    PeopleService people;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    FollowJobs jobs;

    TestUser asha;
    TestUser ravi;
    String trip;
    String visitKey;

    @BeforeEach
    void raviFollowsTheCollectionOfAsha() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        trip = collections.create(asha, "Trip to Goa");
        collections.addNew(asha, trip, ThingKind.NOTE, "Plan");
        visitKey = collections.visit(asha, trip);
        follow(ravi).andExpect(status().isNoContent());
    }

    @Test
    void theOwnerSeesOnlyHowManyPeopleFollow() throws Exception {
        String seenByAsha = textOf(collections
                .open(asha, trip)
                .andExpect(jsonPath("$.followers").value(1))
                .andExpect(jsonPath("$.isFollowing").value(false)));

        assertThat(seenByAsha).doesNotContain(ravi.id().toString());
        openShared(ravi).andExpect(jsonPath("$.isFollowing").value(true));
        mvc.perform(delete("/api/v1/shared-collection/follow").with(ravi).header("X-Visit-Key", visitKey))
                .andExpect(status().isNoContent());
        openShared(ravi).andExpect(jsonPath("$.isFollowing").value(false));
    }

    @Test
    void oneEmailTellsHowMuchIsNewWithoutAWordOfTheOwner() throws Exception {
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).isEmpty();

        collections.addNew(asha, trip, ThingKind.NOTE, "Hotel");
        collections.addNew(asha, trip, ThingKind.TASK, "Buy tickets");
        jobs.tellFollowers();

        EmailMessage email = emails.sentTo(ravi.email()).getLast();
        assertThat(email.paragraphs().getFirst())
                .isEqualTo("2 things are new or changed in a collection that you follow.");
        assertThat(String.join(" ", email.paragraphs())).doesNotContain("Goa", "Hotel", "tickets");
        assertThat(email.button().address()).contains("/s/");

        // Not a second one on the same day.
        collections.addNew(asha, trip, ThingKind.NOTE, "Food");
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).hasSize(1);

        aDayPasses();
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).hasSize(2);
    }

    @Test
    void aChangeOfTheOwnerIsNewsButAPrivateThingIsNot() throws Exception {
        String task = collections.addNew(asha, trip, ThingKind.TASK, "Buy tickets");
        jobs.tellFollowers();
        aDayPasses();

        String secret = collections.addNew(asha, trip, ThingKind.NOTE, "Surprise");
        changePlace(secret, "{\"isPrivate\": true}");
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).hasSize(1);

        mvc.perform(json(patch("/api/v1/tasks/" + task).with(asha), "{\"title\": \"Buy two tickets\"}"))
                .andExpect(status().isOk());
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).hasSize(2);

        // Everybody sees it for the first time now.
        aDayPasses();
        changePlace(secret, "{\"isPrivate\": false}");
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).hasSize(3);
    }

    @Test
    void nobodyHearsAboutTheOwnChange() throws Exception {
        TestUser mia = users.createAndLogIn();
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), mia.id(), Right.EDIT);
        mvc.perform(put("/api/v1/collections/" + trip + "/follow").with(mia)).andExpect(status().isNoContent());

        collections.addNew(mia, trip, ThingKind.NOTE, "Food");
        jobs.tellFollowers();

        // Only the invitation, which can come a moment later.
        assertThat(emails.sentTo(mia.email())).noneMatch(email -> email.stop() != null);
        assertThat(emails.sentTo(ravi.email())).hasSize(1);
        assertThat(JsonPath.<List<Object>>read(textOf(collections.open(mia, trip)), "$.things[*].newsAt"))
                .filteredOn(Objects::isNull)
                .hasSize(1);
    }

    @Test
    void nothingComesWhileTheLinkIsOffAndNothingFromThatTimeLater() throws Exception {
        changeLink("{\"turnedOff\": true}");
        collections.addNew(asha, trip, ThingKind.NOTE, "Hotel");
        jobs.tellFollowers();

        changeLink("{\"turnedOff\": false}");
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).isEmpty();
    }

    @Test
    void theLinkInTheEmailStopsItWithoutALogin() throws Exception {
        collections.addNew(asha, trip, ThingKind.NOTE, "Hotel");
        jobs.tellFollowers();
        String address = emails.sentTo(ravi.email()).getLast().stop().address();
        String key = address.substring(address.indexOf('=') + 1);

        stopWith("wrong").andExpect(status().isNoContent());
        collections.open(asha, trip).andExpect(jsonPath("$.followers").value(1));

        stopWith(key).andExpect(status().isNoContent());
        collections.open(asha, trip).andExpect(jsonPath("$.followers").value(0));
    }

    /** The emails for a login or a new password are more important. */
    @Test
    void theseEmailsWaitWhenWeSentManyAlready() throws Exception {
        jdbc.sql("""
                        INSERT INTO notifications (id, account_id, kind, source_id, due_at, sent_at)
                        SELECT uuidv7(), ?, 'TASK_REMINDER', uuidv7(), now(), now() - n * INTERVAL '1 second'
                        FROM generate_series(1, 200) n
                        """).param(asha.id()).update();
        collections.addNew(asha, trip, ThingKind.NOTE, "Hotel");

        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).isEmpty();

        jdbc.sql("DELETE FROM notifications WHERE account_id = ?")
                .param(asha.id())
                .update();
        jobs.tellFollowers();
        assertThat(emails.sentTo(ravi.email())).hasSize(1);
    }

    private void aDayPasses() {
        jdbc.sql("UPDATE collection_followers SET last_email_at = last_email_at - INTERVAL '1 day'")
                .update();
    }

    private ResultActions follow(TestUser user) throws Exception {
        return mvc.perform(put("/api/v1/shared-collection/follow").with(user).header("X-Visit-Key", visitKey));
    }

    private ResultActions openShared(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/shared-collection").with(user).header("X-Visit-Key", visitKey));
    }

    private void changePlace(String thingId, String changes) throws Exception {
        String place = collections.findPlace(asha, trip, thingId);

        mvc.perform(json(
                        patch("/api/v1/collections/" + trip + "/things/" + place)
                                .with(asha),
                        changes))
                .andExpect(status().is2xxSuccessful());
    }

    private void changeLink(String changes) throws Exception {
        mvc.perform(json(patch("/api/v1/collections/" + trip + "/share").with(asha), changes))
                .andExpect(status().isOk());
    }

    private ResultActions stopWith(String key) throws Exception {
        return mvc.perform(
                json(post("/api/v1/stopped-follows").with(csrf().asHeader()), "{\"key\": \"%s\"}".formatted(key)));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
