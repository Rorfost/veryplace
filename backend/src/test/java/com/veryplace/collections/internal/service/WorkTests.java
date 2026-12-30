package com.veryplace.collections.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import java.util.UUID;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@AppTest
class WorkTests {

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
    WorkJobs jobs;

    TestUser asha;
    TestUser ravi;
    TestUser mia;
    String party;
    String cake;
    String place;

    @BeforeEach
    void createCollection() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        mia = users.createAndLogIn();
        party = collections.create(asha, "Party");
        cake = collections.addNew(asha, party, ThingKind.TASK, "Cake");
        place = collections.findPlace(asha, party, cake);
        give(ravi, Right.VIEW);
        give(mia, Right.VIEW);
    }

    /** Two people click at the same moment. */
    @Test
    void onlyOneGetsTheLastPlace() throws Exception {
        allowTaking("OPEN", false);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first =
                    executor.submit(() -> take(ravi).andReturn().getResponse().getStatus());
            var second =
                    executor.submit(() -> take(mia).andReturn().getResponse().getStatus());

            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(200, 409);
        }

        read(asha)
                .andExpect(jsonPath("$.places[0].taken").value(1))
                .andExpect(jsonPath("$.places[0].workers[0].person.name").isNotEmpty());
    }

    @Test
    void aFinishedTaskIsDoneForTheOwnerToo() throws Exception {
        allowTaking("OPEN", false);
        take(ravi);
        String work = myWork(ravi);

        send(ravi, put("/api/v1/my-work/" + work), "{\"isDone\": true}").andExpect(status().isNoContent());

        assertThat(isTaskDone()).isTrue();
        send(ravi, put("/api/v1/my-work/" + work), "{\"isDone\": false}");
        assertThat(isTaskDone()).isFalse();
    }

    @Test
    void theOwnerChecksItFirst() throws Exception {
        allowTaking("OPEN", true);
        take(ravi);
        String work = myWork(ravi);

        send(ravi, put("/api/v1/my-work/" + work), "{\"isDone\": true}");
        read(asha).andExpect(jsonPath("$.places[0].workers[0].state").value("WAITING"));
        assertThat(isTaskDone()).isFalse();

        String address = "/api/v1/collections/" + party + "/work/" + work;
        send(asha, put(address), "{\"isDone\": false, \"answer\": \"The candles are missing\"}");
        mvc.perform(get("/api/v1/my-work").with(ravi))
                .andExpect(jsonPath("$.work[0].answer").value("The candles are missing"))
                .andExpect(jsonPath("$.work[0].state").value("TAKEN"));
        // The words are only for this person and the owner.
        read(mia)
                .andExpect(jsonPath("$.places[0].workers[0].person").isNotEmpty())
                .andExpect(jsonPath("$.places[0].workers[0].answer").value(nullValue()));

        send(asha, put(address), "{\"isDone\": true}");
        assertThat(isTaskDone()).isTrue();
    }

    @Test
    void giveWorkWithOneEmailAndGetItBack() throws Exception {
        String drinks = collections.addNew(asha, party, ThingKind.TASK, "Drinks");
        String personId = people.findPeople(asha.id(), AccessKind.COLLECTION, UUID.fromString(party)).stream()
                .filter(person -> person.accountId().equals(ravi.id()))
                .findFirst()
                .orElseThrow()
                .id()
                .toString();
        jdbc.sql("DELETE FROM notifications").update();

        send(asha, post("/api/v1/collections/" + party + "/given-work"), """
                {"placeIds": ["%s", "%s"], "personId": "%s", "note": "Before Friday, please"}
                """.formatted(
                                place, collections.findPlace(asha, party, drinks), personId))
                .andExpect(status().isOk());
        jobs.tellPeople();
        assertThat(newsFor(ravi)).isEmpty();

        jdbc.sql("UPDATE collection_work SET taken_at = now() - INTERVAL '11 minutes' WHERE account_id = ?")
                .param(ravi.id())
                .update();
        jobs.tellPeople();
        jobs.tellPeople();

        assertThat(newsFor(ravi)).singleElement().satisfies(email -> {
            assertThat(email.paragraphs().getFirst()).contains("gave you 2 things to do");
            assertThat(email.subject() + email.paragraphs()).doesNotContain("Cake", "Party", "Friday");
            assertThat(email.button().address()).endsWith("/tasks/given");
        });
        mvc.perform(get("/api/v1/my-work").with(ravi))
                .andExpect(jsonPath("$.work", hasSize(2)))
                .andExpect(jsonPath("$.work[0].note").value("Before Friday, please"))
                .andExpect(jsonPath("$.work[0].collectionName").value("Party"))
                .andExpect(jsonPath("$.work[0].path").value("/collections/" + party));

        // "I can't"
        mvc.perform(delete("/api/v1/my-work/" + myWork(ravi)).with(ravi)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/my-work").with(ravi)).andExpect(jsonPath("$.work", hasSize(1)));
    }

    @Test
    void nobodyGetsEmailsThatTheyTurnedOff() throws Exception {
        jdbc.sql("DELETE FROM notifications").update();
        send(
                        ravi,
                        put("/api/v1/email-settings"),
                        "{\"work\": false, \"votes\": true, \"waitingThings\": true, \"follows\": true}")
                .andExpect(jsonPath("$.work").value(false));
        jdbc.sql("""
                        INSERT INTO collection_work (collection_id, place_id, account_id, given_by, taken_at)
                        VALUES (?, ?, ?, ?, now() - INTERVAL '1 hour')
                        """)
                .params(UUID.fromString(party), UUID.fromString(place), ravi.id(), asha.id())
                .update();

        jobs.tellPeople();

        assertThat(newsFor(ravi)).isEmpty();
    }

    /** The owner must not find out who buys what: not here, not in the history, and not in the export. */
    @Test
    void aWishListKeepsItsSecret() throws Exception {
        allowTaking("SECRET", false);
        String before = textOf(read(asha));
        String visit = collections.visit(asha, party);

        take(ravi).andExpect(jsonPath("$.places[0].taken").value(1));
        send(ravi, put("/api/v1/my-work/" + myWork(ravi)), "{\"isDone\": true}");

        assertThat(textOf(read(asha))).isEqualTo(before);
        assertThat(isTaskDone()).isFalse();
        take(asha).andExpect(jsonPath("$.code").value("TAKING_NOT_POSSIBLE"));
        send(asha, post("/api/v1/collections/" + party + "/given-work"), "{\"placeIds\": [\"%s\"]}".formatted(place))
                .andExpect(jsonPath("$.code").value("WORK_IS_SECRET"));
        mvc.perform(get("/api/v1/collections/" + party + "/history").with(asha))
                .andExpect(content().string(not(containsString(ravi.id().toString()))));

        // The owner could also look with a private window, so nobody sees it without a login.
        mvc.perform(get("/api/v1/shared-collection/work").header("X-Visit-Key", visit))
                .andExpect(jsonPath("$.isHidden").value(true))
                .andExpect(jsonPath("$.places[0].taken").value(nullValue()))
                .andExpect(jsonPath("$.places[0].workers", hasSize(0)));
        // Others with a login know only that it is taken.
        read(mia)
                .andExpect(jsonPath("$.places[0].taken").value(1))
                .andExpect(jsonPath("$.places[0].workers", hasSize(0)));

        // The secret does not come out later.
        allowTaking("OPEN", false);
        read(asha).andExpect(jsonPath("$.places[0].taken").value(0));
    }

    @Test
    void somebodyWithTheLinkTakesSomethingWithALogin() throws Exception {
        allowTaking("OPEN", false);
        String visit = collections.visit(asha, party);
        String body = "{\"placeId\": \"%s\"}".formatted(place);
        TestUser guest = users.createAndLogIn();

        mvc.perform(post("/api/v1/shared-collection/taken-things")
                        .with(csrf().asHeader())
                        .header("X-Visit-Key", visit)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
        send(guest, post("/api/v1/shared-collection/taken-things").header("X-Visit-Key", visit), body)
                .andExpect(jsonPath("$.places[0].workers[0].isMe").value(true));
        mvc.perform(get("/api/v1/my-work").with(guest))
                .andExpect(jsonPath("$.work[0].path").value(not(startsWith("/collections/"))));

        // Without the link, the person does not have it anymore, and it is free again.
        mvc.perform(delete("/api/v1/collections/" + party + "/share").with(asha));
        mvc.perform(get("/api/v1/my-work").with(guest)).andExpect(jsonPath("$.work", hasSize(0)));
        read(asha).andExpect(jsonPath("$.places[0].taken").value(0));
    }

    private void allowTaking(String taking, boolean checksWork) throws Exception {
        send(asha, put("/api/v1/collections/" + party + "/work-rules"), """
                {"taking": "%s", "checksWork": %s, "tellsDone": false}
                """.formatted(taking, checksWork))
                .andExpect(status().isOk());
    }

    private void give(TestUser person, Right right) {
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(party), person.id(), right);
    }

    private ResultActions read(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/collections/" + party + "/work").with(user))
                .andExpect(status().isOk());
    }

    private ResultActions take(TestUser user) throws Exception {
        return send(user, post("/api/v1/collections/" + party + "/things/" + place + "/take"), "{}");
    }

    private String myWork(TestUser user) throws Exception {
        return JsonPath.read(textOf(mvc.perform(get("/api/v1/my-work").with(user))), "$.work[0].id");
    }

    private boolean isTaskDone() {
        return jdbc.sql("SELECT done_at IS NOT NULL FROM tasks WHERE id = ?")
                .param(UUID.fromString(cake))
                .query(Boolean.class)
                .single();
    }

    /** Without the email that somebody shared the collection. */
    private List<EmailMessage> newsFor(TestUser user) {
        return emails.sentTo(user.email()).stream()
                .filter(email -> !email.subject().endsWith("with you"))
                .toList();
    }

    private ResultActions send(TestUser user, MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
