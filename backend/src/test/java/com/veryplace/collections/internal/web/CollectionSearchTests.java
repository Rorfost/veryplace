package com.veryplace.collections.internal.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.storage.FileStorageTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Collections in the search, and the search in one collection. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class CollectionSearchTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser raj;

    @BeforeEach
    void createUser() throws Exception {
        raj = users.createAndLogIn();
    }

    @Test
    void collectionsComeBeforeSingleThings() throws Exception {
        collections.createThing(raj, ThingKind.NOTE, "Goa hotel");
        collections.create(raj, "Trip to Goa");

        find("{\"words\": \"goa\"}")
                .andExpect(jsonPath("$.collections[*].name", contains("Trip to Goa")))
                .andExpect(jsonPath("$.items[*].name", contains("Goa hotel")));
    }

    @Test
    void onlySomeCollectionsAreOnTopAndAllAreInTheirOwnSearch() throws Exception {
        for (int i = 1; i <= 7; i++) {
            collections.create(raj, "Goa " + i);
        }

        find("{\"words\": \"goa\"}")
                .andExpect(jsonPath("$.collections", hasSize(5)))
                .andExpect(jsonPath("$.items", empty()));
        find("{\"words\": \"goa\", \"kind\": \"COLLECTION\"}")
                .andExpect(jsonPath("$.collections", empty()))
                .andExpect(jsonPath("$.items", hasSize(7)));
    }

    @Test
    void searchesOnlyInOneCollection() throws Exception {
        String trip = collections.create(raj, "Goa");
        collections.addNew(raj, trip, ThingKind.NOTE, "Goa hotel");
        collections.addNew(raj, trip, ThingKind.TASK, "Goa train");
        collections.createThing(raj, ThingKind.NOTE, "Goa diary");

        find("{\"words\": \"goa\", \"collectionId\": \"%s\"}".formatted(trip))
                .andExpect(jsonPath("$.collections", empty()))
                .andExpect(jsonPath("$.items[*].name", containsInAnyOrder("Goa hotel", "Goa train")));
        find("{\"words\": \"\", \"collectionId\": \"%s\"}".formatted(trip)).andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    void aCollectionOfSomebodyElseFindsNothing() throws Exception {
        String trip = collections.create(raj, "Goa");
        collections.addNew(raj, trip, ThingKind.NOTE, "Goa hotel");
        raj = users.createAndLogIn();
        collections.createThing(raj, ThingKind.NOTE, "Goa diary");

        find("{\"words\": \"goa\", \"collectionId\": \"%s\"}".formatted(trip)).andExpect(jsonPath("$.items", empty()));
    }

    private ResultActions find(String body) throws Exception {
        return mvc.perform(post("/api/v1/search")
                .with(raj)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
