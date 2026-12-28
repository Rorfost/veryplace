package com.veryplace.tasks.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The tags of a task. {@code TagControllerTests} checks the tags themselves. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class TaskTagTests {

    private static final String TASKS = "/api/v1/tasks";
    private static final String TAGS = "/api/v1/tags";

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
    void changesTheTagsOfATask() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String home = createTag("home");
        String task = createTask(work, ideas);

        changeTags(task, ideas, home)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));

        // Another change leaves them there.
        update(task, "{\"done\": true}").andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));
        show(task).andExpect(jsonPath("$.tagIds", containsInAnyOrder(ideas, home)));

        changeTags(task).andExpect(jsonPath("$.tagIds", empty()));
        show(task).andExpect(jsonPath("$.tagIds", empty()));
    }

    @Test
    void showsTheTasksWithATag() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String both = createTask(work, ideas);
        createTask(ideas);
        createTask();

        mvc.perform(get(TASKS).param("tagId", work).with(asha))
                .andExpect(jsonPath("$.items[*].id", contains(both)))
                .andExpect(jsonPath("$.items[0].tagIds", containsInAnyOrder(work, ideas)));
    }

    @Test
    void leavesOutTagsThatAreGoneOrOfAnotherUser() throws Exception {
        String foreign = createTag("work");
        asha = users.createAndLogIn();
        String own = createTag("work");

        String task = createTask(foreign, own, UUID.randomUUID().toString());
        show(task).andExpect(jsonPath("$.tagIds", contains(own)));

        changeTags(task, own, foreign).andExpect(status().isOk()).andExpect(jsonPath("$.tagIds", contains(own)));
        assertThat(tasksWith(foreign)).isZero();
    }

    @Test
    void hasALimit() throws Exception {
        String task = createTask();
        String[] tooMany = Collections.nCopies(21, UUID.randomUUID().toString()).toArray(String[]::new);

        changeTags(task, tooMany)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("tagIds"));
    }

    @Test
    void deletingATagKeepsTheTasks() throws Exception {
        String work = createTag("work");
        String ideas = createTag("ideas");
        String task = createTask(work, ideas);
        String deleted = createTask(work);
        mvc.perform(delete(TASKS + "/" + deleted).with(asha)).andExpect(status().isNoContent());

        mvc.perform(delete(TAGS + "/" + work).with(asha)).andExpect(status().isNoContent());

        show(task).andExpect(status().isOk()).andExpect(jsonPath("$.tagIds", contains(ideas)));
        assertThat(tasksWith(work)).isZero();
    }

    @Test
    void aRestoredTaskHasItsTagsAgain() throws Exception {
        String work = createTag("work");
        String task = createTask(work);
        mvc.perform(delete(TASKS + "/" + task).with(asha)).andExpect(status().isNoContent());

        mvc.perform(post(TASKS + "/" + task + "/restore").with(asha)).andExpect(jsonPath("$.tagIds", contains(work)));
    }

    /** Without the lock, a task could get a tag that is deleted at the same moment. */
    @RepeatedTest(5)
    void neverKeepsATagThatIsGone() throws Exception {
        String work = createTag("work");
        String task = createTask();

        CompletableFuture<Integer> change = inBackground(json(patch(TASKS + "/" + task), tagsOf(work)));
        CompletableFuture<Integer> remove = inBackground(delete(TAGS + "/" + work));

        assertThat(change.join()).isEqualTo(200);
        assertThat(remove.join()).isEqualTo(204);
        assertThat(tasksWith(work)).isZero();
    }

    private CompletableFuture<Integer> inBackground(MockHttpServletRequestBuilder request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return mvc.perform(request.with(asha)).andReturn().getResponse().getStatus();
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        });
    }

    private long tasksWith(String tagId) {
        return jdbc.sql("SELECT count(*) FROM task_tags WHERE tag_id = ?")
                .param(UUID.fromString(tagId))
                .query(Long.class)
                .single();
    }

    private String createTag(String name) throws Exception {
        return idOf(mvc.perform(
                json(post(TAGS), "{\"name\": \"%s\"}".formatted(name)).with(asha)));
    }

    private String createTask(String... tagIds) throws Exception {
        return idOf(mvc.perform(
                json(post(TASKS), "{\"title\": \"Pay rent\", " + tagsOf(tagIds).substring(1))
                        .with(asha)));
    }

    private ResultActions changeTags(String taskId, String... tagIds) throws Exception {
        return update(taskId, tagsOf(tagIds));
    }

    private ResultActions update(String taskId, String body) throws Exception {
        return mvc.perform(json(patch(TASKS + "/" + taskId), body).with(asha));
    }

    private ResultActions show(String taskId) throws Exception {
        return mvc.perform(get(TASKS + "/" + taskId).with(asha));
    }

    private static String tagsOf(String... tagIds) {
        return "{\"tagIds\": [%s]}"
                .formatted(Arrays.stream(tagIds).map("\"%s\""::formatted).collect(Collectors.joining(", ")));
    }

    private static String idOf(ResultActions result) throws Exception {
        String answer =
                result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        return JsonPath.read(answer, "$.id");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
