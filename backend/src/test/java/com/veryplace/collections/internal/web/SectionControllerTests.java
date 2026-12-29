package com.veryplace.collections.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.storage.FileStorageTestConfiguration;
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

/** The headings in a collection, the order of its things, and the own ticks. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestCollections.class
})
@SpringBootTest
@AutoConfigureMockMvc
class SectionControllerTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser raj;
    String trip;

    @BeforeEach
    void createCollection() throws Exception {
        raj = users.createAndLogIn();
        trip = collections.create(raj, "Trip to Goa");
    }

    @Test
    void theNewestSectionIsAtTheEnd() throws Exception {
        createSection("Day 1");
        createSection(" Day\n 2 ");

        showCollection().andExpect(jsonPath("$.sections[*].title", contains("Day 1", "Day 2")));
    }

    @Test
    void refusesWhatIsEmptyOrTooLong() throws Exception {
        String section = createSection("Day 1");

        send(post(sections()), "{\"title\": \"  \"}").andExpect(status().isBadRequest());
        send(post(sections()), "{\"title\": \"%s\"}".formatted("a".repeat(81))).andExpect(status().isBadRequest());
        send(patch(sections() + "/" + section), "{\"title\": \" \"}").andExpect(status().isBadRequest());
    }

    @Test
    void hasALimit() throws Exception {
        for (int i = 1; i <= 50; i++) {
            createSection("Day " + i);
        }

        send(post(sections()), "{\"title\": \"Day 51\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_SECTIONS"));
    }

    @Test
    void renamesAndMovesASection() throws Exception {
        String first = createSection("Day 1");
        String second = createSection("Day 2");

        change(first, "{\"title\": \"Monday\"}").andExpect(status().isNoContent());
        change(second, "{\"afterSectionId\": null}").andExpect(status().isNoContent());
        showCollection().andExpect(jsonPath("$.sections[*].title", contains("Day 2", "Monday")));

        change(second, "{\"afterSectionId\": \"%s\"}".formatted(first)).andExpect(status().isNoContent());
        showCollection().andExpect(jsonPath("$.sections[*].title", contains("Monday", "Day 2")));

        change(second, "{\"afterSectionId\": \"%s\"}".formatted(UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SECTION_NOT_FOUND"));
    }

    @Test
    void thingsWithoutASectionComeFirstAndThenTheOnesOfEachSection() throws Exception {
        String first = createSection("Day 1");
        String second = createSection("Day 2");
        String beach = addNote("Beach");
        String boat = addNote("Boat");
        String train = addNote("Train");

        moveToSection(beach, second);
        moveToSection(boat, first);

        assertOrder("Train", "Boat", "Beach");
        showCollection().andExpect(jsonPath("$.things[1].sectionId").value(first));

        // The whole section moves with its things.
        change(second, "{\"afterSectionId\": null}");
        assertOrder("Train", "Beach", "Boat");

        // Always to the end of the section.
        moveToSection(train, first);
        assertOrder("Beach", "Boat", "Train");

        changePlace(boat, "{\"sectionId\": null}");
        assertOrder("Boat", "Beach", "Train");
    }

    @Test
    void behindAThingMeansInItsSection() throws Exception {
        String section = createSection("Day 1");
        String beach = addNote("Beach");
        String boat = addNote("Boat");
        String train = addNote("Train");
        moveToSection(beach, section);
        moveToSection(boat, section);

        changePlace(train, "{\"afterPlaceId\": \"%s\"}".formatted(placeOf(beach)));
        assertOrder("Beach", "Train", "Boat");
        showCollection().andExpect(jsonPath("$.things[1].sectionId").value(section));

        // To the start of its section, and not of the collection.
        changePlace(boat, "{\"afterPlaceId\": null}");
        assertOrder("Boat", "Beach", "Train");
        showCollection().andExpect(jsonPath("$.things[0].sectionId").value(section));
    }

    @Test
    void cannotMoveIntoASectionOfAnotherCollection() throws Exception {
        String beach = addNote("Beach");
        String here = trip;
        trip = collections.create(raj, "Work");
        String elsewhere = createSection("Monday");
        trip = here;

        changePlace(beach, "{\"sectionId\": \"%s\"}".formatted(elsewhere), 404);
        showCollection().andExpect(jsonPath("$.things[0].sectionId").isEmpty());
    }

    /** Only the heading goes, and never what is under it. */
    @Test
    void theThingsOfADeletedSectionStay() throws Exception {
        String first = createSection("Day 1");
        String second = createSection("Day 2");
        addNote("Train");
        moveToSection(addNote("Beach"), first);
        moveToSection(addNote("Boat"), second);

        mvc.perform(delete(sections() + "/" + second).with(raj)).andExpect(status().isNoContent());
        assertOrder("Train", "Beach", "Boat");
        showCollection().andExpect(jsonPath("$.things[2].sectionId").value(first));

        mvc.perform(delete(sections() + "/" + first).with(raj)).andExpect(status().isNoContent());
        assertOrder("Train", "Beach", "Boat");
        showCollection()
                .andExpect(jsonPath("$.sections", empty()))
                .andExpect(jsonPath("$.things[2].sectionId").isEmpty());
    }

    // Steps

    @Test
    void ticksAreNotTheSameAsATaskThatIsDone() throws Exception {
        collections.addNew(raj, trip, ThingKind.TASK, "Buy tickets");
        String place = placeOf(taskId());
        turnOnSteps(trip);

        tick(place, true).andExpect(status().isNoContent());
        tick(place, true).andExpect(status().isNoContent());

        showCollection()
                .andExpect(jsonPath("$.tickedPlaceIds", contains(place)))
                .andExpect(jsonPath("$.things[0].task.isDone").value(false));

        tick(place, false).andExpect(status().isNoContent());
        showCollection().andExpect(jsonPath("$.tickedPlaceIds", empty()));
    }

    @Test
    void ignoresAPlaceOfAnotherCollection() throws Exception {
        String beach = addNote("Beach");
        String other = collections.create(raj, "Work");
        collections.add(raj, other, ThingKind.NOTE, beach);
        turnOnSteps(trip);
        turnOnSteps(other);

        tick(collections.findPlace(raj, other, beach), true).andExpect(status().isNoContent());

        showCollection().andExpect(jsonPath("$.tickedPlaceIds", empty()));
        collections.open(raj, other).andExpect(jsonPath("$.tickedPlaceIds", empty()));
    }

    private void turnOnSteps(String collectionId) throws Exception {
        send(patch("/api/v1/collections/" + collectionId), "{\"hasSteps\": true}")
                .andExpect(status().isOk());
    }

    private String taskId() throws Exception {
        return collections.read(raj, trip, "id").getFirst();
    }

    private String addNote(String title) throws Exception {
        return collections.addNew(raj, trip, ThingKind.NOTE, title);
    }

    private String placeOf(String thingId) throws Exception {
        return collections.findPlace(raj, trip, thingId);
    }

    private void moveToSection(String thingId, String sectionId) throws Exception {
        changePlace(thingId, "{\"sectionId\": \"%s\"}".formatted(sectionId));
    }

    private void changePlace(String thingId, String changes) throws Exception {
        changePlace(thingId, changes, 204);
    }

    private void changePlace(String thingId, String changes, int answer) throws Exception {
        send(patch("/api/v1/collections/%s/things/%s".formatted(trip, placeOf(thingId))), changes)
                .andExpect(status().is(answer));
    }

    private void assertOrder(String... names) throws Exception {
        assertThat(collections.read(raj, trip, "name")).containsExactly(names);
    }

    private ResultActions tick(String placeId, boolean isTicked) throws Exception {
        return send(
                put("/api/v1/collections/" + trip + "/ticks"),
                "{\"placeIds\": [\"%s\"], \"isTicked\": %s}".formatted(placeId, isTicked));
    }

    private String sections() {
        return "/api/v1/collections/" + trip + "/sections";
    }

    private String createSection(String title) throws Exception {
        String body = "{\"title\": \"%s\"}".formatted(title.replace("\n", "\\n"));

        return JsonPath.read(
                send(post(sections()), body)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.id");
    }

    private ResultActions change(String sectionId, String changes) throws Exception {
        return send(patch(sections() + "/" + sectionId), changes);
    }

    private ResultActions showCollection() throws Exception {
        return collections.open(raj, trip).andExpect(status().isOk());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(
                request.with(raj).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
