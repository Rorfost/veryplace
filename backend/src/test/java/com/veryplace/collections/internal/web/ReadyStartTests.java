package com.veryplace.collections.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.internal.service.ReadyStart;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AppTest
class ReadyStartTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestCollections collections;

    TestUser asha;

    @BeforeEach
    void createAUser() throws Exception {
        asha = users.createAndLogIn();
    }

    @ParameterizedTest
    @EnumSource
    void theNewCollectionHasEverythingThatTheListSays(ReadyStart start) throws Exception {
        String list = mvc.perform(get("/api/v1/ready-starts").with(asha))
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<String> promised =
                JsonPath.read(list, "$.starts[?(@.id == '%s')].parts[*].things[*].name".formatted(start));

        String id = use(start);

        assertThat(collections.read(asha, id, "name")).isEqualTo(promised).isNotEmpty();
        collections
                .open(asha, id)
                .andExpect(jsonPath("$.description").isNotEmpty())
                .andExpect(jsonPath("$.share").value(nullValue()));
    }

    @Test
    void aSecondTripGetsANumberAndItsNotesHaveAFormat() throws Exception {
        use(ReadyStart.TRIP);
        String second = use(ReadyStart.TRIP);

        collections
                .open(asha, second)
                .andExpect(jsonPath("$.name").value("Trip (2)"))
                .andExpect(jsonPath("$.sections[*].title", contains("Before we go")));

        String packingList = collections.read(asha, second, "id").getLast();
        mvc.perform(get("/api/v1/notes/" + packingList).with(asha))
                .andExpect(jsonPath("$.content.content", hasSize(1)))
                .andExpect(jsonPath("$.content.content[0].type").value("taskList"))
                .andExpect(jsonPath("$.content.content[0].content", hasSize(5)));
    }

    @Test
    void aSignUpListIsReadyForPeople() throws Exception {
        String list = use(ReadyStart.SIGN_UP_LIST);

        mvc.perform(get("/api/v1/collections/" + list + "/work").with(asha))
                .andExpect(jsonPath("$.taking").value("OPEN"))
                .andExpect(jsonPath("$.places[*].places", contains(1, 3, 2, 1, 1, 3, 3)));
    }

    private String use(ReadyStart start) throws Exception {
        String answer = mvc.perform(post("/api/v1/ready-starts")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"start\": \"%s\"}".formatted(start)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(answer, "$.id");
    }
}
