package com.veryplace.collections.internal.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.storage.FileStorageTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

/** {@link com.veryplace.ownership.OwnershipTests} checks that nobody reaches a collection of another user. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class CollectionControllerTests {

    private static final String COLLECTIONS = "/api/v1/collections";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    @Test
    void createsACollection() throws Exception {
        create("{\"name\": \" Trip\\n to Goa \", \"description\": \" Hotels and tickets \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Trip to Goa"))
                .andExpect(jsonPath("$.description").value("Hotels and tickets"))
                .andExpect(jsonPath("$.things", empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Trips", "TRIPS", " trips "})
    void refusesANameThatExists(String name) throws Exception {
        collections.create(asha, "Trips");
        String work = collections.create(asha, "Work");
        String body = "{\"name\": \"%s\"}".formatted(name);

        create(body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COLLECTION_NAME_TAKEN"));
        update(work, body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COLLECTION_NAME_TAKEN"));
    }

    @Test
    void twoUsersCanHaveTheSameName() throws Exception {
        collections.create(asha, "Trips");
        asha = users.createAndLogIn();

        create("{\"name\": \"Trips\"}").andExpect(status().isCreated());
    }

    @Test
    void refusesWhatIsEmptyOrTooLong() throws Exception {
        String id = collections.create(asha, "Trips");

        create("{\"name\": \"  \"}").andExpect(status().isBadRequest());
        create("{\"name\": \"%s\"}".formatted("a".repeat(81))).andExpect(status().isBadRequest());
        create("{\"name\": \"%s\", \"description\": \"%s\"}".formatted("a".repeat(80), "b".repeat(1000)))
                .andExpect(status().isCreated());

        update(id, "{\"name\": \"  \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
        update(id, "{\"description\": \"%s\"}".formatted("b".repeat(1001))).andExpect(status().isBadRequest());
    }

    @Test
    void changesOnlyWhatTheRequestHas() throws Exception {
        String id = collections.create(asha, "Trips");

        update(id, "{\"description\": \"All our trips\"}")
                .andExpect(jsonPath("$.name").value("Trips"))
                .andExpect(jsonPath("$.description").value("All our trips"));
        update(id, "{\"name\": \"TRIPS\"}")
                .andExpect(jsonPath("$.name").value("TRIPS"))
                .andExpect(jsonPath("$.description").value("All our trips"));
        update(id, "{\"description\": null}")
                .andExpect(jsonPath("$.description").value(nullValue()));
    }

    /** Also when only the things in it changed. */
    @Test
    void theOneThatWasUsedLastComesFirst() throws Exception {
        String trips = collections.create(asha, "Trips");
        String work = collections.create(asha, "Work");

        showAll().andExpect(jsonPath("$.items[*].id", contains(work, trips)));

        collections.addNew(asha, trips, ThingKind.NOTE, "Plan");

        showAll().andExpect(jsonPath("$.items[*].id", contains(trips, work)));
    }

    @Test
    void countsTheThingsOfEachKindWithoutTheTrash() throws Exception {
        String trips = collections.create(asha, "Trips");
        collections.create(asha, "Empty");
        collections.addNew(asha, trips, ThingKind.NOTE, "Plan");
        collections.addNew(asha, trips, ThingKind.NOTE, "List");
        collections.addNew(asha, trips, ThingKind.TEXT, "Code");
        String deleted = collections.addNew(asha, trips, ThingKind.TASK, "Pack");
        mvc.perform(delete("/api/v1/tasks/" + deleted).with(asha)).andExpect(status().isNoContent());

        showAll()
                .andExpect(jsonPath("$.items[0].things[*].kind", contains("NOTE", "TEXT")))
                .andExpect(jsonPath("$.items[0].things[*].count", contains(2, 1)))
                .andExpect(jsonPath("$.items[1].things", empty()));
    }

    @Test
    void hasALimit() throws Exception {
        jdbc.sql("INSERT INTO collections (account_id, name) SELECT ?, 'Collection ' || n FROM generate_series(1, ?) n")
                .params(asha.id(), CollectionService.MAX_COLLECTIONS)
                .update();

        create("{\"name\": \"One more\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_COLLECTIONS"));
    }

    // The trash

    @Test
    void aDeletedCollectionKeepsItsThingsAndComesBackWithThem() throws Exception {
        String trips = collections.create(asha, "Trips");
        String plan = collections.addNew(asha, trips, ThingKind.NOTE, "Plan");
        String ticket = collections.addNew(asha, trips, ThingKind.FILE, "ticket.pdf");

        mvc.perform(delete(COLLECTIONS + "/" + trips).with(asha)).andExpect(status().isNoContent());

        collections.open(asha, trips).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/notes/" + plan).with(asha)).andExpect(status().isOk());

        restore(trips).andExpect(status().isOk()).andExpect(jsonPath("$.things[*].id", contains(plan, ticket)));
    }

    @Test
    void cannotComeBackWhenItsNameIsTaken() throws Exception {
        String trips = collections.create(asha, "Trips");
        mvc.perform(delete(COLLECTIONS + "/" + trips).with(asha));
        collections.create(asha, "trips");

        restore(trips)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COLLECTION_NAME_TAKEN"));
    }

    private ResultActions showAll() throws Exception {
        return mvc.perform(get(COLLECTIONS).with(asha)).andExpect(status().isOk());
    }

    private ResultActions create(String body) throws Exception {
        return send(post(COLLECTIONS), body);
    }

    private ResultActions update(String id, String body) throws Exception {
        return send(patch(COLLECTIONS + "/" + id), body);
    }

    private ResultActions restore(String id) throws Exception {
        return mvc.perform(post(COLLECTIONS + "/" + id + "/restore").with(asha));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(asha).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
