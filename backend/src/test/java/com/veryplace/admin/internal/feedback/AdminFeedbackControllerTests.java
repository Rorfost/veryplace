package com.veryplace.admin.internal.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.common.TestPictures;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** {@link com.veryplace.ownership.OwnershipTests} checks that only the admin reaches these addresses. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class,
    TestAdmin.class
})
@SpringBootTest
@AutoConfigureMockMvc
class AdminFeedbackControllerTests {

    private static final String ADDRESS = "/api/v1/admin/feedback";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    FakeFileStorage storage;

    TestUser asha;
    TestUser admin;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbc.sql("DELETE FROM feedback").update();

        asha = users.createAndLogIn();
        admin = admins.createAndOpenArea();
    }

    @AfterEach
    void repairTheStorage() {
        storage.reset();
    }

    @Test
    void showsAMessageAndWhoSentIt() throws Exception {
        String username = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, asha.id())
                .update();
        UUID id = sendMessage("PROBLEM", "The page is empty.\nPlease help.");

        show(id).andExpect(status().isOk())
                .andExpect(jsonPath("$.message.message").value("The page is empty.\nPlease help."))
                .andExpect(jsonPath("$.message.kind").value("PROBLEM"))
                .andExpect(jsonPath("$.message.status").value("NEW"))
                .andExpect(jsonPath("$.message.page").value("/links"))
                .andExpect(jsonPath("$.message.windowWidth").value(1280))
                .andExpect(jsonPath("$.message.windowHeight").value(720))
                .andExpect(jsonPath("$.message.browser").value("Chrome"))
                .andExpect(jsonPath("$.message.system").value("Windows"))
                .andExpect(jsonPath("$.message.hasScreenshot").value(false))
                .andExpect(jsonPath("$.sender.username").value(username))
                .andExpect(jsonPath("$.sender.email").value(asha.email()));
    }

    @Test
    void showsASenderWhoIsDeleted() throws Exception {
        UUID id = sendMessage("IDEA", "Dark mode for emails");
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(asha.id())
                .update();

        show(id).andExpect(jsonPath("$.sender.email").value(asha.email()))
                .andExpect(jsonPath("$.sender.status").value("DELETED"));
    }

    @Test
    void filtersByStatusAndKind() throws Exception {
        UUID problem = sendMessage("PROBLEM", "One");
        UUID idea = sendMessage("IDEA", "Two");
        changeStatus(sendMessage("IDEA", "Three"), "RESOLVED");

        list("?status=NEW")
                .andExpect(jsonPath("$.items[*].id", contains(idea.toString(), problem.toString())))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
        list("?status=NEW&kind=PROBLEM").andExpect(jsonPath("$.items[*].message", contains("One")));
        list("?status=NEW&kind=OTHER").andExpect(jsonPath("$.items", empty()));
        list("?status=RESOLVED").andExpect(jsonPath("$.items[*].message", contains("Three")));
        list("?status=IN_PROGRESS").andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void aLongListComesInPages() throws Exception {
        jdbc.sql("""
                        INSERT INTO feedback (id, account_id, kind, message, created_at)
                        SELECT uuidv7(), uuidv4(), 'IDEA', 'Idea ' || n, now() FROM generate_series(1, 25) n
                        """).update();

        String first = list("?status=NEW&kind=IDEA")
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andExpect(jsonPath("$.items[0].message").value("Idea 25"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        list("?status=NEW&kind=IDEA&cursor=" + JsonPath.read(first, "$.nextCursor"))
                .andExpect(jsonPath("$.items", hasSize(5)))
                .andExpect(jsonPath("$.items[4].message").value("Idea 1"))
                .andExpect(jsonPath("$.nextCursor", nullValue()));
    }

    /** In every direction, because a problem can come back. */
    @Test
    void changesTheStatus() throws Exception {
        UUID id = sendMessage("PROBLEM", "One");

        for (String status : new String[] {"IN_PROGRESS", "RESOLVED", "NEW"}) {
            changeStatus(id, status)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message.status").value(status));
            list("?status=" + status).andExpect(jsonPath("$.items", hasSize(1)));
        }
    }

    // The picture

    @Test
    void showsThePictureAndNoBrowserKeepsIt() throws Exception {
        UUID id = sendMessage("PROBLEM", "One");
        addPicture(id);
        show(id).andExpect(jsonPath("$.message.hasScreenshot").value(true));

        byte[] picture = openPicture(id)
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        TestPictures.assertLooksLike(TestPictures.read(picture), 100, 100, Color.BLUE);
    }

    /** The user can add it while the admin already looks at the message. */
    @Test
    void aNewStatusDoesNotRemoveThePicture() throws Exception {
        UUID id = sendMessage("PROBLEM", "One");
        addPicture(id);

        changeStatus(id, "IN_PROGRESS")
                .andExpect(jsonPath("$.message.hasScreenshot").value(true));
    }

    @Test
    void saysWhenThereIsNoPicture() throws Exception {
        openPicture(sendMessage("PROBLEM", "One"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SCREENSHOT_NOT_FOUND"));
    }

    @Test
    void saysWhenTheStorageIsOff() throws Exception {
        UUID id = sendMessage("PROBLEM", "One");
        addPicture(id);
        storage.switchOff();

        openPicture(id)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SCREENSHOTS_OFF"));
    }

    // Wrong requests

    @ParameterizedTest
    @ValueSource(strings = {"?status=OLD", "?status=NEW&kind=JOKE", "?status=NEW&cursor=abc"})
    void refusesAWrongFilter(String filter) throws Exception {
        mvc.perform(get(ADDRESS + filter).with(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void saysWhenTheMessageIsGone() throws Exception {
        UUID unknown = UUID.randomUUID();

        for (ResultActions answer : List.of(show(unknown), changeStatus(unknown, "RESOLVED"), openPicture(unknown))) {
            answer.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("FEEDBACK_NOT_FOUND"));
        }
        assertThat(jdbc.sql("SELECT count(*) FROM feedback")
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    // Helpers

    private UUID sendMessage(String kind, String message) throws Exception {
        String answer = mvc.perform(post("/api/v1/feedback")
                        .with(asha)
                        .header(
                                "User-Agent",
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko)"
                                        + " Chrome/143.0.0.0 Safari/537.36")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "kind",
                                kind,
                                "message",
                                message,
                                "page",
                                "/links",
                                "windowWidth",
                                1280,
                                "windowHeight",
                                720))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(answer, "$.id"));
    }

    private void addPicture(UUID id) throws Exception {
        byte[] picture = TestPictures.draw("png", 200, 200, Color.BLUE);

        mvc.perform(multipart("/api/v1/feedback/{feedbackId}/screenshot", id)
                        .file(new MockMultipartFile("file", "a.png", "image/png", picture))
                        .with(asha))
                .andExpect(status().isCreated());
    }

    private ResultActions list(String filter) throws Exception {
        return mvc.perform(get(ADDRESS + filter).with(admin)).andExpect(status().isOk());
    }

    private ResultActions show(UUID id) throws Exception {
        return mvc.perform(get(ADDRESS + "/{feedbackId}", id).with(admin));
    }

    private ResultActions openPicture(UUID id) throws Exception {
        return mvc.perform(get(ADDRESS + "/{feedbackId}/screenshot", id).with(admin));
    }

    private ResultActions changeStatus(UUID id, String status) throws Exception {
        return mvc.perform(patch(ADDRESS + "/{feedbackId}", id)
                .with(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("status", status))));
    }
}
