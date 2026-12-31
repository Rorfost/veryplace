package com.veryplace.admin.internal.controls;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.controls.AppSwitch;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** What the admin changes for everybody. */
@AppTest
class ControlControllerTests {

    private static final String CONTROLS = "/api/v1/admin/controls";
    private static final String BANNED = "/api/v1/admin/banned-usernames";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    TestUser admin;
    TestUser asha;

    @BeforeEach
    void openArea() throws Exception {
        admin = admins.createAndOpenArea();
        asha = users.createAndLogIn();
    }

    @AfterEach
    void bringEverythingBack() {
        jdbc.sql("DELETE FROM switched_off").update();
        jdbc.sql("DELETE FROM announcement").update();
    }

    @Test
    void nobodyCanUploadWhileUploadsAreOff() throws Exception {
        String fileId = JsonPath.read(
                upload().andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.id");

        turn(AppSwitch.UPLOADS, false)
                .andExpect(jsonPath("$.switches[?(@.part == 'UPLOADS')].isOn").value(false));

        upload().andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SWITCHED_OFF"));
        // What somebody has stays open.
        mvc.perform(get("/api/v1/files/" + fileId + "/content").with(asha)).andExpect(status().isOk());

        turn(AppSwitch.UPLOADS, true);
        upload().andExpect(status().isCreated());
        assertThat(savedKinds()).containsExactly("SWITCHED_OFF", "SWITCHED_ON");
    }

    @Test
    void nobodySignsUpWhileTheSignUpIsOff() throws Exception {
        turn(AppSwitch.SIGN_UP, false);

        send(post("/api/v1/auth/signup").with(asha), """
                {"name": "Ravi", "email": "%s@example.com", "password": "correct horse battery"}
                """.formatted(UUID.randomUUID()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SWITCHED_OFF"));
    }

    @Test
    void nobodySharesWithoutAnAccountWhileThatIsOff() throws Exception {
        turn(AppSwitch.GUEST_SHARING, false);

        mvc.perform(get("/api/v1/guest-sharing"))
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void everybodySeesTheMessageUntilItEnds() throws Exception {
        send(put(CONTROLS + "/announcement").with(admin), """
                {"kind": "WARNING", "text": "  We are away at 22:00 UTC.  "}""").andExpect(status().isOk());

        mvc.perform(get("/api/v1/announcement"))
                .andExpect(jsonPath("$.announcement.text").value("We are away at 22:00 UTC."))
                .andExpect(jsonPath("$.announcement.shownUntil", nullValue()));

        jdbc.sql("UPDATE announcement SET shown_until = now() - INTERVAL '1 second'")
                .update();
        mvc.perform(get("/api/v1/announcement")).andExpect(jsonPath("$.announcement", nullValue()));
    }

    @Test
    void theAdminTakesTheMessageAway() throws Exception {
        send(put(CONTROLS + "/announcement").with(admin), """
                {"kind": "INFO", "text": "Hello"}""");

        mvc.perform(delete(CONTROLS + "/announcement").with(admin)).andExpect(jsonPath("$.announcement", nullValue()));
        assertThat(savedKinds()).containsExactly("ANNOUNCEMENT_SHOWN", "ANNOUNCEMENT_REMOVED");
    }

    @Test
    void nobodyCanChooseABannedUsername() throws Exception {
        String username = "bad_" + UUID.randomUUID().toString().substring(0, 8);

        mvc.perform(put(BANNED + "/" + username).with(admin)).andExpect(status().isNoContent());
        mvc.perform(get(BANNED).with(admin)).andExpect(jsonPath("$[*].username", hasItem(username)));
        choose(username).andExpect(status().isConflict());

        mvc.perform(delete(BANNED + "/" + username).with(admin)).andExpect(status().isNoContent());
        choose(username).andExpect(status().isOk());

        // It belongs to somebody now.
        mvc.perform(put(BANNED + "/" + username).with(admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_IN_USE"));
        assertThat(savedKinds()).containsExactly("USERNAME_BANNED", "USERNAME_ALLOWED");
    }

    private ResultActions turn(AppSwitch part, boolean isOn) throws Exception {
        return send(put(CONTROLS + "/switches/" + part).with(admin), "{\"isOn\": %s}".formatted(isOn))
                .andExpect(status().isOk());
    }

    private ResultActions upload() throws Exception {
        var file = new MockMultipartFile(
                "file",
                UUID.randomUUID() + ".txt",
                "text/plain",
                UUID.randomUUID().toString().getBytes());

        return mvc.perform(multipart("/api/v1/files").file(file).with(asha));
    }

    private ResultActions choose(String username) throws Exception {
        return send(patch("/api/v1/accounts/me/username").with(asha), "{\"username\": \"%s\"}".formatted(username));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private List<String> savedKinds() {
        return jdbc.sql("SELECT kind FROM admin_actions WHERE admin_id = ? ORDER BY id")
                .param(admin.id())
                .query(String.class)
                .list();
    }
}
