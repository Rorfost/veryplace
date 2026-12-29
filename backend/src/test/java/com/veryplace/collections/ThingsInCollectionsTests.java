package com.veryplace.collections;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestCollections.class})
@SpringBootTest
@AutoConfigureMockMvc
class ThingsInCollectionsTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser asha;
    String trips;

    @BeforeEach
    void createCollection() throws Exception {
        asha = users.createAndLogIn();
        trips = collections.create(asha, "Trips");
    }

    @ParameterizedTest
    @CsvSource({"NOTE, notes", "BOOKMARK, bookmarks"})
    void aListShowsOnlyTheThingsOfOneCollection(ThingKind kind, String list) throws Exception {
        String inside = collections.addNew(asha, trips, kind, "Goa");
        collections.createThing(asha, kind, "Work");
        collections.addNew(asha, collections.create(asha, "Home"), kind, "Garden");

        show(asha, list, trips).andExpect(jsonPath("$.items[*].id", contains(inside)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"notes", "bookmarks"})
    void aCollectionOfSomebodyElseIsEmpty(String list) throws Exception {
        ThingKind kind = list.equals("notes") ? ThingKind.NOTE : ThingKind.BOOKMARK;
        collections.addNew(asha, trips, kind, "Goa");
        TestUser ravi = users.createAndLogIn();
        collections.createThing(ravi, kind, "Goa");

        show(ravi, list, trips).andExpect(jsonPath("$.items", empty()));
        show(ravi, list, UUID.randomUUID().toString()).andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void aSearchLooksOnlyInTheCollection() throws Exception {
        String inside = collections.addNew(asha, trips, ThingKind.NOTE, "Goa hotel");
        collections.createThing(asha, ThingKind.NOTE, "Goa food");

        mvc.perform(get("/api/v1/notes")
                        .param("search", "goa")
                        .param("collectionId", trips)
                        .with(asha))
                .andExpect(jsonPath("$.items[*].id", contains(inside)));
    }

    /** One in the trash does not count, because nobody can open it. */
    @Test
    void aBookmarkSaysWhereItIs() throws Exception {
        String bookmark = collections.addNew(asha, trips, ThingKind.BOOKMARK, "Trains");
        String asia = collections.create(asha, "asia");
        collections.add(asha, asia, ThingKind.BOOKMARK, bookmark).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/bookmarks").with(asha))
                .andExpect(jsonPath("$.items[0].collectionIds", contains(asia, trips)));

        mvc.perform(delete("/api/v1/collections/" + asia).with(asha)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/bookmarks/" + bookmark).with(asha))
                .andExpect(jsonPath("$.collectionIds", contains(trips)));
        show(asha, "bookmarks", asia).andExpect(jsonPath("$.items", empty()));
    }

    private ResultActions show(TestUser user, String list, String collectionId) throws Exception {
        return mvc.perform(get("/api/v1/" + list)
                        .param("collectionId", collectionId)
                        .with(user))
                .andExpect(status().isOk());
    }
}
