package com.veryplace.collections.internal;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Links with "Can edit", and the list of everything that other people can open. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class OpenDoorTests {

    private static final String SHARED_BY_ME = "/api/v1/shared-by-me";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    @Autowired
    PeopleService people;

    TestUser asha;
    TestUser ravi;
    String trip;
    String share;

    @BeforeEach
    void createUsers() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        trip = collections.create(asha, "Trip");
        share = "/api/v1/collections/" + trip + "/share";
    }

    // A link with "Can edit"

    @Test
    void aLinkCannotEditUntilTheOwnerSaysSo() throws Exception {
        String key = visit(createLink("{}"));

        join(key)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EDITING_NOT_POSSIBLE"));
        collections.open(ravi, trip).andExpect(status().isNotFound());
    }

    @Test
    void whoOpenedTheLinkCanEditWithALogin() throws Exception {
        String key = visit(createLink("{}", "{\"visitorsCanEdit\": true}"));

        mvc.perform(post("/api/v1/joined-things").with(csrf().asHeader()).header("X-Visit-Key", key))
                .andExpect(status().isUnauthorized());
        join(key)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("COLLECTION"))
                .andExpect(jsonPath("$.itemId").value(trip));

        collections.open(ravi, trip).andExpect(jsonPath("$.access.right").value("EDIT"));
        mvc.perform(get("/api/v1/access/COLLECTION/" + trip).with(asha))
                .andExpect(jsonPath("$.people[*].cameWithLink", contains(true)));
    }

    /** The key only comes after the password. A visit without editing gives no right either. */
    @Test
    void theRulesOfTheLinkStillCount() throws Exception {
        String url = createLink("{\"password\": \"goa2026\"}", "{\"visitorsCanEdit\": true}");
        String key = JsonPath.read(textOf(open(url, "{\"password\": \"goa2026\"}")), "$.collection.visitKey");
        change("{\"turnedOff\": true}");

        join(key).andExpect(status().isGone());
        join("a".repeat(43)).andExpect(status().is4xxClientError());
        collections.open(ravi, trip).andExpect(status().isNotFound());
    }

    @Test
    void aRemovedPersonCannotComeBackWithTheLink() throws Exception {
        String url = createLink("{}", "{\"visitorsCanEdit\": true}");
        join(visit(url)).andExpect(status().isOk());

        var person = people.findPeople(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip))
                .getFirst();
        people.takeAway(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), person.id());

        join(visit(url))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CANNOT_JOIN"));
        collections.open(ravi, trip).andExpect(status().isNotFound());
    }

    @Test
    void aNoteCanBeEditedWithItsLinkToo() throws Exception {
        String note = collections.createThing(asha, ThingKind.NOTE, "Plan");
        String url = JsonPath.read(textOf(send(asha, post("/api/v1/notes/" + note + "/share"), "{}")), "$.url");
        send(asha, patch("/api/v1/notes/" + note + "/share"), "{\"visitorsCanEdit\": true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visitorsCanEdit").value(true));

        String key = JsonPath.read(textOf(open(url, "{}")), "$.editKey");
        join(key).andExpect(jsonPath("$.kind").value("NOTE"));

        send(ravi, patch("/api/v1/notes/" + note + "/text"), "{\"version\": 1, \"title\": \"Our plan\"}")
                .andExpect(status().isOk());
    }

    @Test
    void aFileNeverLetsVisitorsEdit() throws Exception {
        String file = collections.createThing(asha, ThingKind.FILE, "tickets.pdf");
        send(asha, post("/api/v1/files/" + file + "/share"), "{}").andExpect(status().isCreated());

        send(asha, patch("/api/v1/files/" + file + "/share"), "{\"visitorsCanEdit\": true}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EDITING_NOT_POSSIBLE"));
    }

    // Shared with me, in the search

    @Test
    void theSearchFindsWhatOthersShareInAPartOfItsOwn() throws Exception {
        String note = collections.createThing(asha, ThingKind.NOTE, "Hotel plan");
        collections.createThing(asha, ThingKind.NOTE, "Hotel secret");
        collections.createThing(ravi, ThingKind.NOTE, "Hotel ideas");
        people.give(asha.id(), AccessKind.NOTE, UUID.fromString(note), ravi.id(), Right.VIEW);

        search(ravi, "hotel")
                .andExpect(jsonPath("$.items[*].name", contains("Hotel ideas")))
                .andExpect(jsonPath("$.shared[*].name", contains("Hotel plan")))
                .andExpect(jsonPath("$.shared[0].owner").isNotEmpty());

        send(asha, put(SHARED_BY_ME + "/NOTE/" + note + "/closed"), "{}").andExpect(status().isNoContent());
        search(ravi, "hotel").andExpect(jsonPath("$.shared", empty()));
    }

    /** People in the list count like an open link, until the owner closes it. */
    @Test
    void theListsSayWhatIsShared() throws Exception {
        String note = collections.createThing(asha, ThingKind.NOTE, "Plan");
        people.give(asha.id(), AccessKind.NOTE, UUID.fromString(note), ravi.id(), Right.VIEW);
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), ravi.id(), Right.VIEW);

        mvc.perform(get("/api/v1/notes").with(asha))
                .andExpect(jsonPath("$.items[0].isShared").value(true));
        mvc.perform(get("/api/v1/collections").with(asha))
                .andExpect(jsonPath("$.items[0].isShared").value(true));

        send(asha, put(SHARED_BY_ME + "/NOTE/" + note + "/closed"), "{}").andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notes").with(asha))
                .andExpect(jsonPath("$.items[0].isShared").value(false));
    }

    // Shared by me

    @Test
    void showsEverythingThatOthersCanOpen() throws Exception {
        collections.create(asha, "Only mine");
        createLink("{}", "{\"visitorsCanEdit\": true}");
        String note = collections.createThing(asha, ThingKind.NOTE, "Plan");
        people.give(asha.id(), AccessKind.NOTE, UUID.fromString(note), ravi.id(), Right.VIEW);
        String file = collections.createThing(asha, ThingKind.FILE, "tickets.pdf");
        send(asha, post("/api/v1/files/" + file + "/share"), "{}").andExpect(status().isCreated());
        collections.createThing(asha, ThingKind.LINK, "a.example");

        mvc.perform(get(SHARED_BY_ME).with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].name", containsInAnyOrder("Trip", "Plan", "tickets.pdf")))
                .andExpect(jsonPath("$.items[?(@.name == 'Trip')].canVisitorsEdit", contains(true)))
                .andExpect(jsonPath("$.items[?(@.name == 'Plan')].people", contains(1)))
                .andExpect(jsonPath("$.items[?(@.name == 'Plan')].hasLink", contains(false)))
                .andExpect(jsonPath("$.items[?(@.name == 'tickets.pdf')].hasLink", contains(true)))
                .andExpect(jsonPath("$.openLinks").value(1))
                .andExpect(jsonPath("$.openTexts").value(0));
        mvc.perform(get(SHARED_BY_ME).with(ravi)).andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void closesAThingForAllOthersAndOpensItAgain() throws Exception {
        String url = createLink("{}");
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), ravi.id(), Right.VIEW);
        String closed = SHARED_BY_ME + "/COLLECTION/" + trip + "/closed";

        // Twice, because somebody clicks again on another device.
        mvc.perform(put(closed).with(asha)).andExpect(status().isNoContent());
        mvc.perform(put(closed).with(asha)).andExpect(status().isNoContent());

        collections.open(ravi, trip).andExpect(status().isNotFound());
        open(url, "{}").andExpect(status().isGone());
        collections.open(asha, trip).andExpect(status().isOk());
        mvc.perform(get(SHARED_BY_ME).with(asha)).andExpect(jsonPath("$.items[*].isClosed", contains(true)));
        mvc.perform(get("/api/v1/access/COLLECTION/" + trip).with(asha))
                .andExpect(jsonPath("$.isClosed").value(true))
                .andExpect(jsonPath("$.people.length()").value(1));

        mvc.perform(delete(closed).with(asha)).andExpect(status().isNoContent());
        collections.open(ravi, trip).andExpect(status().isOk());
        open(url, "{}").andExpect(status().isOk());
    }

    @Test
    void aLinkThatWasOffStaysOff() throws Exception {
        String url = createLink("{}", "{\"turnedOff\": true}");
        String closed = SHARED_BY_ME + "/COLLECTION/" + trip + "/closed";

        mvc.perform(put(closed).with(asha)).andExpect(status().isNoContent());
        mvc.perform(delete(closed).with(asha)).andExpect(status().isNoContent());

        open(url, "{}").andExpect(status().isGone());
    }

    /** A closed note is still in a shared collection, because the owner put it there. */
    @Test
    void aClosedNoteStaysOpenInACollection() throws Exception {
        String note = collections.addNew(asha, trip, ThingKind.NOTE, "Plan");
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(trip), ravi.id(), Right.VIEW);

        mvc.perform(put(SHARED_BY_ME + "/NOTE/" + note + "/closed").with(asha)).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/notes/" + note).with(ravi)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/access/NOTE/" + note).with(asha))
                .andExpect(jsonPath("$.through[*].name", contains("Trip")))
                .andExpect(jsonPath("$.through[*].people", contains(1)));
    }

    /** Creates the link and returns its address. */
    private String createLink(String rules, String... changes) throws Exception {
        String url = JsonPath.read(textOf(send(asha, post(share), rules).andExpect(status().isCreated())), "$.url");

        for (String change : changes) {
            change(change);
        }

        return url;
    }

    private void change(String rules) throws Exception {
        send(asha, patch(share), rules).andExpect(status().isOk());
    }

    private String visit(String url) throws Exception {
        return JsonPath.read(textOf(open(url, "{}")), "$.collection.visitKey");
    }

    private ResultActions open(String url, String body) throws Exception {
        String code = url.substring(url.lastIndexOf('/') + 1);

        return mvc.perform(post("/api/v1/shared-items/" + code + "/opens")
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions search(TestUser user, String words) throws Exception {
        return send(user, post("/api/v1/search"), "{\"words\": \"%s\"}".formatted(words))
                .andExpect(status().isOk());
    }

    private ResultActions join(String key) throws Exception {
        return mvc.perform(post("/api/v1/joined-things").with(ravi).header("X-Visit-Key", key));
    }

    private ResultActions send(TestUser user, MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(user).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
