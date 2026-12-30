package com.veryplace.votes.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
import com.veryplace.account.AccountDataRemover;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.email.EmailMessage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionOperations;

@AppTest
class VoteTests {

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
    VoteJobs jobs;

    @Autowired
    List<AccountDataRemover> removers;

    @Autowired
    TransactionOperations transactions;

    TestUser asha;
    TestUser ravi;
    String trip;

    @BeforeEach
    void createCollection() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        trip = collections.create(asha, "Trip");
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), ravi.id(), Right.VIEW);
    }

    @Test
    void everybodyHasOneVoteAndCanChangeIt() throws Exception {
        String vote = startQuestion(rules("true", "ALWAYS"));
        List<String> days = answersOf(vote);

        choose(ravi, vote, days.get(0)).andExpect(status().isOk());
        choose(ravi, vote, days.get(1))
                .andExpect(jsonPath("$.voters").value(1))
                .andExpect(jsonPath("$.answers[0].result.yes").value(0))
                .andExpect(jsonPath("$.answers[1].result.yes").value(1))
                .andExpect(jsonPath("$.answers[1].result.people[0].isMe").value(true));

        // One choice, and only from the list.
        choose(ravi, vote, days.get(0), days.get(1))
                .andExpect(jsonPath("$.code").value("INVALID_VOTE"));
        choose(ravi, vote, UUID.randomUUID().toString()).andExpect(status().isBadRequest());
        read(asha)
                .andExpect(jsonPath("$.votes[0].answers[1].result.people[0].person.name")
                        .isNotEmpty());
    }

    @Test
    void aVoteWithoutNamesHidesTheNumbersUntilThreePeopleVoted() throws Exception {
        String vote = startQuestion(rules("false", "ALWAYS"));
        String friday = answersOf(vote).getFirst();
        TestUser mia = give(users.createAndLogIn());

        choose(asha, vote, friday);
        choose(ravi, vote, friday)
                .andExpect(jsonPath("$.voters").value(2))
                .andExpect(jsonPath("$.hidden").value("TOO_FEW"))
                .andExpect(jsonPath("$.answers[0].result").value(nullValue()));
        choose(mia, vote, friday)
                .andExpect(jsonPath("$.answers[0].result.yes").value(3))
                .andExpect(jsonPath("$.answers[0].result.people", hasSize(0)));

        // Afterwards only the numbers are left, so nobody can ever find out more.
        send(asha, post("/api/v1/votes/" + vote + "/end"), "{}")
                .andExpect(jsonPath("$.answers[0].result.yes").value(3))
                .andExpect(jsonPath("$.missing").value(nullValue()));
        assertThat(countBallots(vote)).isZero();
        send(asha, post("/api/v1/votes/" + vote + "/reopen"), "{}")
                .andExpect(jsonPath("$.code").value("VOTE_NAMES_STAY_HIDDEN"));
        choose(mia, vote, friday).andExpect(jsonPath("$.code").value("VOTE_ENDED"));
    }

    @Test
    void theResultWaitsUntilTheEnd() throws Exception {
        String vote = startQuestion(rules("true", "AT_END"));
        String friday = answersOf(vote).getFirst();

        choose(ravi, vote, friday)
                .andExpect(jsonPath("$.hidden").value("AT_END"))
                .andExpect(jsonPath("$.answers[0].mine").value("YES"))
                .andExpect(jsonPath("$.answers[0].result").value(nullValue()));
        send(asha, post("/api/v1/votes/" + vote + "/end"), "{}").andExpect(status().isOk());

        read(ravi).andExpect(jsonPath("$.votes[0].answers[0].result.yes").value(1));
    }

    @Test
    void somebodyWhoLostTheAccessDoesNotCount() throws Exception {
        String vote = startQuestion(rules("true", "ALWAYS"));
        choose(ravi, vote, answersOf(vote).getFirst());
        UUID personId = people.findPeople(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip))
                .getFirst()
                .id();

        people.takeAway(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), personId);

        read(asha).andExpect(jsonPath("$.votes[0].voters").value(0));
    }

    /** The things of the collection, without the ones that only the owner sees. */
    @Test
    void peopleVoteOnThingsAndTheOwnerDecides() throws Exception {
        String hotel = collections.addNew(asha, trip, ThingKind.NOTE, "Hotel");
        String secret = collections.addNew(asha, trip, ThingKind.NOTE, "Secret");
        send(
                asha,
                patch("/api/v1/collections/" + trip + "/things/" + collections.findPlace(asha, trip, secret)),
                "{\"isPrivate\": true}");
        String vote = start("""
                {"about": "THINGS", "way": "HEARTS", "rules": %s}
                """.formatted(rules("true", "ALWAYS")));
        String place = collections.findPlace(asha, trip, hotel);

        read(ravi)
                .andExpect(jsonPath("$.votes[0].answers", hasSize(1)))
                .andExpect(jsonPath("$.votes[0].answers[0].text").value("Hotel"));
        choose(ravi, vote, place).andExpect(status().isOk());

        send(ravi, put("/api/v1/votes/" + vote + "/chosen"), "{\"answerId\": \"%s\"}".formatted(place))
                .andExpect(status().isForbidden());
        send(asha, put("/api/v1/votes/" + vote + "/chosen"), "{\"answerId\": \"%s\"}".formatted(place))
                .andExpect(jsonPath("$.chosenId").value(place));
    }

    @Test
    void visitorsSeeTheQuestionButVoteOnlyWithALogin() throws Exception {
        String vote = startQuestion(rules("true", "ALWAYS"));
        String friday = answersOf(vote).getFirst();
        choose(ravi, vote, friday);
        String visit = collections.visit(asha, trip);
        String body = "{\"voteId\": \"%s\", \"vote\": {\"choices\": [{\"answerId\": \"%s\", \"choice\": \"YES\"}]}}"
                .formatted(vote, friday);

        mvc.perform(get("/api/v1/shared-collection/votes").header("X-Visit-Key", visit))
                .andExpect(jsonPath("$.votes[0].question").value("Which day?"))
                .andExpect(jsonPath("$.votes[0].cannotVote").value("LOG_IN"))
                .andExpect(jsonPath("$.votes[0].answers[0].result").value(nullValue()));
        mvc.perform(put("/api/v1/shared-collection/my-vote")
                        .with(csrf().asHeader())
                        .header("X-Visit-Key", visit)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());

        TestUser mia = users.createAndLogIn();
        send(mia, put("/api/v1/shared-collection/my-vote").header("X-Visit-Key", visit), body)
                .andExpect(jsonPath("$.voters").value(2))
                .andExpect(jsonPath("$.answers[0].result.yes").value(2));
    }

    @Test
    void theOwnerRemindsOnlyTheMissingPeopleAndOnlyOnce() throws Exception {
        TestUser mia = give(users.createAndLogIn());
        String vote = startQuestion(rules("true", "ALWAYS"));
        choose(ravi, vote, answersOf(vote).getFirst());
        jdbc.sql("DELETE FROM notifications").update();

        send(asha, post("/api/v1/votes/" + vote + "/reminders"), "{}").andExpect(status().isOk());
        jobs.remind();

        assertThat(newsFor(ravi)).isEmpty();
        assertThat(newsFor(mia))
                .singleElement()
                .satisfies(email ->
                        assertThat(email.subject() + email.paragraphs()).doesNotContain("Which day", "Trip"));
        send(asha, post("/api/v1/votes/" + vote + "/reminders"), "{}").andExpect(status().isConflict());
    }

    /** The numbers stay correct for the others, but nothing leads to the person anymore. */
    @Test
    void theVoteOfADeletedAccountStaysWithoutTheName() throws Exception {
        String vote = startQuestion(rules("true", "ALWAYS"));
        choose(ravi, vote, answersOf(vote).getFirst());

        transactions.executeWithoutResult(_ -> removers.forEach(remover -> remover.removeAll(ravi.id())));

        assertThat(jdbc.sql("SELECT count(*) FROM vote_ballots WHERE account_id = ?")
                        .param(ravi.id())
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    private TestUser give(TestUser user) {
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), user.id(), Right.VIEW);

        return user;
    }

    private static String rules(String showsNames, String showsResult) {
        return """
                {"question": "Which day?", "showsNames": %s, "showsResult": "%s",
                    "visitorsSeeResult": false, "onlyPeople": false, "peopleAddAnswers": false}
                """.formatted(showsNames, showsResult);
    }

    private String startQuestion(String rules) throws Exception {
        return start("""
                {"about": "ANSWERS", "way": "CHOOSE", "rules": %s,
                    "answers": [{"text": "Friday"}, {"day": "2030-06-15"}]}
                """.formatted(rules));
    }

    private String start(String body) throws Exception {
        return JsonPath.read(
                textOf(send(asha, post("/api/v1/collections/" + trip + "/votes"), body)
                        .andExpect(status().isCreated())),
                "$.id");
    }

    private List<String> answersOf(String vote) throws Exception {
        return JsonPath.read(textOf(read(asha)), "$.votes[?(@.id == '%s')].answers[*].id".formatted(vote));
    }

    private ResultActions read(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/collections/" + trip + "/votes").with(user));
    }

    private ResultActions choose(TestUser user, String vote, String... answers) throws Exception {
        String choices = Stream.of(answers)
                .map(answer -> "{\"answerId\": \"%s\", \"choice\": \"YES\"}".formatted(answer))
                .collect(Collectors.joining(", "));

        return send(user, put("/api/v1/votes/" + vote + "/my-vote"), "{\"choices\": [%s]}".formatted(choices));
    }

    private int countBallots(String vote) {
        return jdbc.sql("SELECT count(*) FROM vote_ballots WHERE vote_id = ?")
                .param(UUID.fromString(vote))
                .query(Integer.class)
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
