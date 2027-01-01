package com.veryplace.comments.internal.service;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.collections.TestCollections;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The owner and the invited people talk about a collection. Nobody else sees a word of it. */
@AppTest
class CommentTests {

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
    String course;

    @BeforeEach
    void ashaInvitesRavi() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
        course = collections.create(asha, "Photo course");
        people.give(asha.id(), AccessKind.COLLECTION, UUID.fromString(course), ravi.id(), Right.VIEW);
    }

    @Test
    void theOwnerAndInvitedPeopleTalkTogether() throws Exception {
        write(asha, "Which day?").andExpect(status().isCreated());
        write(ravi, "  Friday is fine.\\nAfter 6. ").andExpect(status().isCreated());

        show(asha)
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.comments[*].text", contains("Friday is fine.\nAfter 6.", "Which day?")))
                .andExpect(jsonPath("$.comments[*].isMine", contains(false, true)))
                .andExpect(jsonPath("$.comments[*].canDelete", contains(true, true)))
                .andExpect(jsonPath("$.comments[0].person.name").value("Test user"));
        show(ravi).andExpect(jsonPath("$.comments[*].canDelete", contains(true, false)));
        write(ravi, "   ").andExpect(status().isBadRequest());
    }

    @Test
    void somebodyWithOnlyTheLinkSeesNothing() throws Exception {
        write(asha, "Which day?");
        collections.visit(asha, course);
        TestUser visitor = users.createAndLogIn();

        show(visitor).andExpect(status().isNotFound());
        write(visitor, "Hello").andExpect(status().isNotFound());
    }

    @Test
    void onlyTheWriterAndTheOwnerDeleteAComment() throws Exception {
        String ofAsha = idOf(write(asha, "Which day?"));
        String ofRavi = idOf(write(ravi, "Friday"));

        remove(ravi, ofAsha)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_MY_COMMENT"));
        remove(asha, ofRavi).andExpect(status().isNoContent());
        remove(asha, ofAsha).andExpect(status().isNoContent());
        show(ravi).andExpect(jsonPath("$.comments", empty()));
    }

    private ResultActions write(TestUser user, String text) throws Exception {
        return mvc.perform(post("/api/v1/collections/" + course + "/comments")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"%s\"}".formatted(text)));
    }

    private ResultActions show(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/collections/" + course + "/comments").with(user));
    }

    private ResultActions remove(TestUser user, String commentId) throws Exception {
        return mvc.perform(request(HttpMethod.DELETE, "/api/v1/collection-comments/" + commentId)
                .with(user));
    }

    private static String idOf(ResultActions written) throws Exception {
        return JsonPath.read(written.andReturn().getResponse().getContentAsString(), "$.id");
    }
}
