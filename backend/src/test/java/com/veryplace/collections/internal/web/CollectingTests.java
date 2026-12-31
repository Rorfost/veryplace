package com.veryplace.collections.internal.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.AccountDataRemover;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionOperations;

/** People send things for a collection of Asha, and she decides. */
@AppTest
class CollectingTests {

    private static final String PAGE = "/api/v1/collecting";
    private static final String OPEN_RULES = rules(false, false, 10);

    private final String network = AccountTestConfiguration.newAddress();
    private final String ravi = UUID.randomUUID().toString();
    private final String mia = UUID.randomUUID().toString();

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    List<AccountDataRemover> removers;

    @Autowired
    TransactionOperations transactions;

    TestUser asha;
    String photos;

    @BeforeEach
    void createCollection() throws Exception {
        asha = users.createAndLogIn();
        photos = collections.create(asha, "Photos of the wedding");
    }

    @Test
    void whatPeopleSendWaitsForTheOwner() throws Exception {
        String visit = start(OPEN_RULES);

        sendNote(visit, ravi, "Ravi", "It was so nice").andExpect(status().isNoContent());
        send(visit, ravi, "{\"url\": \"a.example/map\", \"title\": \"Map\", \"senderName\": \"Ravi\"}")
                .andExpect(status().isNoContent());
        sendFile(visit, ravi, "Ravi", "dance.jpg", 3).andExpect(status().isNoContent());

        collections
                .open(asha, photos)
                .andExpect(jsonPath("$.things", empty()))
                .andExpect(jsonPath("$.waiting").value(3));
        mvc.perform(get("/api/v1/files").with(asha)).andExpect(jsonPath("$.items", empty()));
        waiting()
                .andExpect(jsonPath("$.things[*].kind", contains("NOTE", "BOOKMARK", "FILE")))
                .andExpect(jsonPath("$.things[*].personName", contains("Ravi", "Ravi", "Ravi")))
                .andExpect(jsonPath("$.things[2].file.name").value("dance.jpg"));

        List<String> ids = JsonPath.read(textOf(waiting()), "$.things[*].id");
        decide("keep", ids.get(0), ids.get(1), ids.get(2)).andExpect(status().isNoContent());

        collections
                .open(asha, photos)
                .andExpect(jsonPath("$.waiting").value(0))
                .andExpect(jsonPath("$.things[*].kind", contains("NOTE", "BOOKMARK", "FILE")))
                .andExpect(jsonPath("$.things[*].addedByName", contains("Ravi", "Ravi", "Ravi")));
        mvc.perform(get("/api/v1/files").with(asha)).andExpect(jsonPath("$.items", hasSize(1)));
        page(visit, ravi)
                .andExpect(jsonPath("$.mine[*].isKept", contains(true, true, true)))
                .andExpect(jsonPath("$.left").value(7));
    }

    @Test
    void theOwnerDeletesWhatIsNotNice() throws Exception {
        String visit = start(OPEN_RULES);
        sendFile(visit, ravi, "Ravi", "bad.jpg", 3);
        String id = JsonPath.read(textOf(waiting()), "$.things[0].id");
        String file = JsonPath.read(textOf(waiting()), "$.things[0].file.id");

        mvc.perform(get("/api/v1/waiting-files/" + file + "/content").with(asha))
                .andExpect(status().isOk());
        decide("delete", id).andExpect(status().isNoContent());

        waiting().andExpect(jsonPath("$.things", empty()));
        mvc.perform(get("/api/v1/waiting-files/" + file + "/content").with(asha))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/files/" + file).with(asha)).andExpect(status().isNotFound());
        decide("keep", id).andExpect(status().isNotFound());
    }

    /** The link is only for adding, so it must never show what is in the collection. */
    @Test
    void nobodySeesWhatOthersSent() throws Exception {
        collections.addNew(asha, photos, ThingKind.NOTE, "Our secret");
        String visit = start(OPEN_RULES);
        sendNote(visit, ravi, "Ravi", "It was so nice");

        page(visit, mia)
                .andExpect(jsonPath("$.name").value("Photos of the wedding"))
                .andExpect(jsonPath("$.mine", empty()))
                .andExpect(content().string(not(containsString("secret"))))
                .andExpect(content().string(not(containsString("Ravi"))));
        mvc.perform(get("/api/v1/shared-collection").header("X-Visit-Key", visit))
                .andExpect(status().isGone());
        mvc.perform(post("/api/v1/joined-things").with(users.createAndLogIn()).header("X-Visit-Key", visit))
                .andExpect(status().isGone());
    }

    @Test
    void theOwnerCanShowTheNames() throws Exception {
        collections.addNew(asha, photos, ThingKind.NOTE, "The menu");
        String visit = start(rules(false, true, 10));
        sendNote(visit, ravi, "Ravi", "Not kept yet");

        page(visit, mia)
                .andExpect(jsonPath("$.things[*].name", contains("The menu")))
                .andExpect(content().string(not(containsString("Not kept yet"))));
    }

    /** A link that shows the collection must not work as a link that collects. */
    @Test
    void anotherLinkCannotAddAnything() throws Exception {
        String answer = textOf(json(post("/api/v1/collections/" + photos + "/share"), "{}"));
        String visit = open(JsonPath.read(answer, "$.url"));

        sendNote(visit, ravi, "Ravi", "Hello").andExpect(status().isGone());
    }

    @Test
    void peopleTakeBackOnlyTheirOwnThings() throws Exception {
        String visit = start(OPEN_RULES);
        sendFile(visit, ravi, "Ravi", "dance.jpg", 3);
        String id = JsonPath.read(textOf(page(visit, ravi)), "$.mine[0].id");

        takeBack(visit, mia, id).andExpect(status().isNotFound());
        waiting().andExpect(jsonPath("$.things", hasSize(1)));

        takeBack(visit, ravi, id).andExpect(status().isNoContent());
        waiting().andExpect(jsonPath("$.things", empty()));
    }

    @Test
    void everybodyHasTheLimitOfTheOwner() throws Exception {
        String visit = start(rules(false, false, 1));
        sendNote(visit, ravi, "Ravi", "One").andExpect(status().isNoContent());

        sendNote(visit, ravi, "Ravi", "Two").andExpect(jsonPath("$.code").value("SENDER_LIMIT_REACHED"));
        sendNote(visit, mia, "Mia", "One").andExpect(status().isNoContent());

        // Also after the owner kept it, so nobody can send without an end.
        List<String> ids = JsonPath.read(textOf(waiting()), "$.things[*].id");
        decide("keep", ids.getFirst()).andExpect(status().isNoContent());
        sendNote(visit, ravi, "Ravi", "Two").andExpect(jsonPath("$.code").value("SENDER_LIMIT_REACHED"));
    }

    @Test
    void theRulesCountForEverybody() throws Exception {
        String visit = start(OPEN_RULES);

        send(visit, ravi, "{\"text\": \"Hello\"}").andExpect(jsonPath("$.code").value("SENDER_NAME_NEEDED"));
        send(visit, ravi, "{\"senderName\": \"Ravi\"}").andExpect(status().isBadRequest());
        send(visit, ravi, "{\"senderName\": \"Ravi\", \"url\": \"javascript:alert(1)\"}")
                .andExpect(jsonPath("$.code").value("INVALID_WEBSITE"));
        sendFile(visit, ravi, "Ravi", "virus.exe", 3)
                .andExpect(jsonPath("$.code").value("PROGRAM_NOT_ACCEPTED"));
        sendFile(visit, ravi, "Ravi", "film.mp4", 10 * 1024 * 1024 + 1)
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE_WITHOUT_ACCOUNT"));

        waiting().andExpect(jsonPath("$.things", empty()));
    }

    @Test
    void theOwnerCanAskForALogin() throws Exception {
        String visit = start(rules(true, false, 10));
        TestUser user = users.createAndLogIn();

        sendNote(visit, ravi, "Ravi", "Hello").andExpect(jsonPath("$.code").value("ADDING_NEEDS_LOGIN"));
        mvc.perform(post(PAGE + "/things")
                        .with(user)
                        .header("X-Visit-Key", visit)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Hello\"}"))
                .andExpect(status().isNoContent());

        waiting()
                .andExpect(jsonPath("$.things[0].person.name").isNotEmpty())
                .andExpect(jsonPath("$.things[0].personName").value(nullValue()));

        // Nothing says who it was after the person left, but the thing stays.
        transactions.executeWithoutResult(_ -> removers.forEach(remover -> remover.removeAll(user.id())));
        waiting().andExpect(jsonPath("$.things[0].person").value(nullValue()));
    }

    @Test
    void stoppingKeepsWhatWaits() throws Exception {
        String visit = start(OPEN_RULES);
        sendNote(visit, ravi, "Ravi", "Hello");

        mvc.perform(delete("/api/v1/collections/" + photos + "/collecting").with(asha))
                .andExpect(status().isNoContent());

        sendNote(visit, ravi, "Ravi", "Again").andExpect(jsonPath("$.code").value("SHARED_ITEM_TURNED_OFF"));
        waiting().andExpect(jsonPath("$.things", hasSize(1)));

        // The same link works again.
        json(put("/api/v1/collections/" + photos + "/collecting"), OPEN_RULES);
        sendNote(visit, ravi, "Ravi", "Again").andExpect(status().isNoContent());
    }

    private static String rules(boolean needsLogin, boolean showsThings, int maxThings) {
        return """
                {"needsLogin": %s, "showsThings": %s, "maxThings": %d}
                """.formatted(needsLogin, showsThings, maxThings);
    }

    /** Returns the key of a visit. */
    private String start(String rules) throws Exception {
        String answer = textOf(json(put("/api/v1/collections/" + photos + "/collecting"), rules)
                .andExpect(status().isOk()));

        return open(JsonPath.read(answer, "$.link.share.url"));
    }

    private String open(String url) throws Exception {
        String answer = textOf(mvc.perform(post("/api/v1/shared-items" + url.substring(url.lastIndexOf('/')) + "/opens")
                        .with(csrf().asHeader())
                        .with(AccountTestConfiguration.from(network))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk()));

        return JsonPath.read(answer, "$.collection.visitKey");
    }

    private ResultActions page(String visit, String browser) throws Exception {
        return mvc.perform(get(PAGE).header("X-Visit-Key", visit).header("X-Browser-Key", browser))
                .andExpect(status().isOk());
    }

    private ResultActions sendNote(String visit, String browser, String name, String text) throws Exception {
        return send(visit, browser, "{\"text\": \"%s\", \"senderName\": \"%s\"}".formatted(text, name));
    }

    private ResultActions send(String visit, String browser, String body) throws Exception {
        return mvc.perform(asGuest(post(PAGE + "/things"), visit, browser)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions sendFile(String visit, String browser, String name, String file, int size) throws Exception {
        byte[] content = new byte[size];
        new Random().nextBytes(content);

        return mvc.perform(asGuest(
                        multipart(PAGE + "/files").file(new MockMultipartFile("file", file, "image/jpeg", content)),
                        visit,
                        browser)
                .param("senderName", name));
    }

    private ResultActions takeBack(String visit, String browser, String id) throws Exception {
        return mvc.perform(asGuest(delete(PAGE + "/things/" + id), visit, browser));
    }

    private <B extends AbstractMockHttpServletRequestBuilder<B>> B asGuest(B request, String visit, String browser) {
        return request.with(csrf().asHeader())
                .with(AccountTestConfiguration.from(network))
                .header("X-Visit-Key", visit)
                .header("X-Browser-Key", browser);
    }

    private ResultActions waiting() throws Exception {
        return mvc.perform(
                        get("/api/v1/collections/" + photos + "/waiting-things").with(asha))
                .andExpect(status().isOk());
    }

    private ResultActions decide(String action, String... ids) throws Exception {
        String list = String.join("\", \"", ids);

        return json(
                post("/api/v1/collections/%s/waiting-things/%s".formatted(photos, action)),
                "{\"ids\": [\"%s\"]}".formatted(list));
    }

    private ResultActions json(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(asha).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
