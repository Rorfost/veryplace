package com.veryplace.access.internal.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class SharedThingTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser asha;
    TestUser ravi;
    String raviName;
    String trip;

    @BeforeEach
    void createUsers() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        raviName = chooseUsername(ravi);
        trip = "/api/v1/access/COLLECTION/" + collections.create(asha, "Trip");
    }

    @Test
    void givesAccessByUsername() throws Exception {
        add(trip, raviName, "EDIT").andExpect(status().isNoContent());

        mvc.perform(get(trip).with(asha))
                .andExpect(jsonPath("$.people.length()").value(1))
                .andExpect(jsonPath("$.people[0].person.username").value(raviName))
                .andExpect(jsonPath("$.people[0].right").value("EDIT"));
    }

    @Test
    void addingSomebodyAgainOnlyChangesTheRight() throws Exception {
        add(trip, raviName, "VIEW");
        add(trip, raviName, "EDIT").andExpect(status().isNoContent());

        mvc.perform(get(trip).with(asha)).andExpect(jsonPath("$.people[*].right", contains("EDIT")));
    }

    @Test
    void refusesUnknownPeopleAndTheOwner() throws Exception {
        add(trip, "nobody_has_this", "VIEW")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USERNAME_NOT_FOUND"));
        add(trip, chooseUsername(asha), "VIEW")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("OWN_ACCESS"));
    }

    @Test
    void refusesRightsThatNobodyCanGive() throws Exception {
        for (String right : new String[] {"ADD", "OWNER"}) {
            add(trip, raviName, right)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("RIGHT_NOT_POSSIBLE"));
        }
    }

    @Test
    void changesAndEndsAccess() throws Exception {
        add(trip, raviName, "VIEW");
        String person = trip + "/people/" + idOfThePerson();

        mvc.perform(patch(person)
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"right\": \"EDIT\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get(trip).with(asha)).andExpect(jsonPath("$.people[*].right", contains("EDIT")));

        mvc.perform(delete(person).with(asha)).andExpect(status().isNoContent());
        mvc.perform(get(trip).with(asha)).andExpect(jsonPath("$.people", empty()));
        mvc.perform(delete(person).with(asha))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PERSON_NOT_IN_LIST"));
    }

    @Test
    void anEditorCannotSeeOrChangeThePeople() throws Exception {
        add(trip, raviName, "EDIT");

        mvc.perform(get(trip).with(ravi)).andExpect(status().isNotFound());
        mvc.perform(post(trip + "/people")
                        .with(ravi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"right\": \"EDIT\"}".formatted(raviName)))
                .andExpect(status().isNotFound());
    }

    @Test
    void stopsAfterFiftyPeople() throws Exception {
        UUID collection = UUID.fromString(trip.substring(trip.lastIndexOf('/') + 1));
        jdbc.sql("""
                INSERT INTO access_people (kind, item_id, owner_id, account_id, access_right)
                SELECT 'COLLECTION', ?, ?, uuidv7(), 'VIEW' FROM generate_series(1, 50)
                """).params(collection, asha.id()).update();

        add(trip, raviName, "VIEW")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_PEOPLE"));
    }

    private ResultActions add(String thing, String username, String right) throws Exception {
        return mvc.perform(post(thing + "/people")
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"%s\", \"right\": \"%s\"}".formatted(username, right)));
    }

    private String idOfThePerson() throws Exception {
        return JsonPath.read(
                mvc.perform(get(trip).with(asha)).andReturn().getResponse().getContentAsString(), "$.people[0].id");
    }

    private String chooseUsername(TestUser user) {
        String username = "person_" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, user.id())
                .update();

        return username;
    }
}
