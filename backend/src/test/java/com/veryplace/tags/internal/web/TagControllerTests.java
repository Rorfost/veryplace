package com.veryplace.tags.internal.web;

import static org.hamcrest.Matchers.contains;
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
import com.veryplace.tags.internal.service.TagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

/**
 * {@link com.veryplace.ownership.OwnershipTests} checks that nobody reaches a tag of another user.
 *
 * <p>{@code NoteTagTests} checks the tags of a note.
 */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class TagControllerTests {

    private static final String ADDRESS = "/api/v1/tags";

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
    void createsRenamesAndDeletesTags() throws Exception {
        String ideas = createTag("ideas");
        String work = createTag("Work");
        createTag("recipes");
        showTags().andExpect(jsonPath("$.items[*].name", contains("ideas", "recipes", "Work")));

        rename(ideas, "Zoo")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Zoo"));
        mvc.perform(delete(ADDRESS + "/" + work).with(asha)).andExpect(status().isNoContent());

        showTags().andExpect(jsonPath("$.items[*].name", contains("recipes", "Zoo")));
        mvc.perform(delete(ADDRESS + "/" + work).with(asha))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TAG_NOT_FOUND"));
    }

    @ParameterizedTest
    @CsvSource({"#work,work", "'  ##my \n plans ',my plans", "C#,C#", "વિચાર,વિચાર"})
    void cleansAName(String typed, String saved) throws Exception {
        create(typed)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(saved));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "#", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void refusesANameThatIsEmptyOrTooLong(String name) throws Exception {
        create(name)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"work", "WORK", "#Work"})
    void refusesANameThatExists(String name) throws Exception {
        createTag("Work");
        String ideas = createTag("ideas");

        create(name)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TAG_NAME_TAKEN"));
        rename(ideas, name)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TAG_NAME_TAKEN"));
    }

    @Test
    void twoUsersCanHaveTheSameName() throws Exception {
        createTag("work");
        asha = users.createAndLogIn();

        createTag("work");
        showTags().andExpect(jsonPath("$.items[*].name", contains("work")));
    }

    @Test
    void hasALimit() throws Exception {
        jdbc.sql("INSERT INTO tags (account_id, name) SELECT ?, 'tag ' || n FROM generate_series(1, ?) n")
                .params(asha.id(), TagService.MAX_TAGS)
                .update();

        create("one more")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TOO_MANY_TAGS"));
    }

    private String createTag(String name) throws Exception {
        String answer = create(name)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(answer, "$.id");
    }

    private ResultActions create(String name) throws Exception {
        return mvc.perform(json(post(ADDRESS), name).with(asha));
    }

    private ResultActions rename(String tagId, String name) throws Exception {
        return mvc.perform(json(patch(ADDRESS + "/" + tagId), name).with(asha));
    }

    private ResultActions showTags() throws Exception {
        return mvc.perform(get(ADDRESS).with(asha)).andExpect(status().isOk());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String name) {
        return request.contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"%s\"}".formatted(name.replace("\n", "\\n")));
    }
}
