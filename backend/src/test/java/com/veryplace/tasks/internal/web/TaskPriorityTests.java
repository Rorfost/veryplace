package com.veryplace.tasks.internal.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@AppTest
class TaskPriorityTests {

    private static final String ADDRESS = "/api/v1/tasks";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    @Test
    void savesAndChangesThePriority() throws Exception {
        String id = createTask("LOW");

        update(id, "{\"priority\": \"HIGH\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("HIGH"));

        // Another change leaves it there.
        update(id, "{\"done\": true}").andExpect(jsonPath("$.priority").value("HIGH"));
        update(id, "{\"priority\": null}").andExpect(jsonPath("$.priority").value("HIGH"));
        update(id, "{\"priority\": \"NONE\"}").andExpect(jsonPath("$.priority").value("NONE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"URGENT\"", "\"high\"", "\"\"", "3"})
    void refusesAnyOtherPriority(String priority) throws Exception {
        String id = createTask("LOW");

        update(id, "{\"priority\": %s}".formatted(priority)).andExpect(status().isBadRequest());

        mvc.perform(get(ADDRESS + "/" + id).with(asha))
                .andExpect(jsonPath("$.priority").value("LOW"));
    }

    @Test
    void sortsByPriorityAndThenByAge() throws Exception {
        String none = createTask("NONE");
        String oldHigh = createTask("HIGH");
        String low = createTask("LOW");
        String medium = createTask("MEDIUM");
        String newHigh = createTask("HIGH");

        list("?sort=PRIORITY").andExpect(jsonPath("$.items[*].id", contains(newHigh, oldHigh, medium, low, none)));
        list("?sort=SECRET").andExpect(status().isBadRequest());
    }

    @Test
    void showsOnlyOnePriority() throws Exception {
        createTask("NONE");
        String high = createTask("HIGH");
        createTask("LOW");

        list("?priority=HIGH").andExpect(jsonPath("$.items[*].id", contains(high)));
        list("?priority=MEDIUM").andExpect(jsonPath("$.items", empty()));
        list("?view=DONE&priority=HIGH").andExpect(jsonPath("$.items", empty()));
    }

    private String createTask(String priority) throws Exception {
        String body = "{\"title\": \"Pay rent\", \"priority\": \"%s\"}".formatted(priority);
        ResultActions answer = mvc.perform(post(ADDRESS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(asha))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value(priority));

        return JsonPath.read(textOf(answer), "$.id");
    }

    private ResultActions update(String id, String body) throws Exception {
        return mvc.perform(patch(ADDRESS + "/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(asha));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(get(ADDRESS + query).with(asha));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
