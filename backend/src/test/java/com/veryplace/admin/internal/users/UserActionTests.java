package com.veryplace.admin.internal.users;

import static com.veryplace.account.TestUsers.PASSWORD;
import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.AppTest;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.common.TestPictures;
import com.veryplace.email.EmailMessage;
import java.awt.Color;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/** What each action does for the user, and what the history says about it. */
@AppTest
class UserActionTests {

    private static final String LOG_IN = "/api/v1/auth/login";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    @Autowired
    FakeEmailSender emails;

    TestUser admin;
    TestUser asha;

    @BeforeEach
    void openArea() throws Exception {
        admin = admins.createAndOpenArea();
        asha = users.createAndLogIn();
    }

    // Block

    @Test
    void aBlockStopsEverythingAtOnce() throws Exception {
        TestUser phone = users.logInAgain(asha, "A phone");
        String link = createLink(asha);
        visit(link).andExpect(status().isOk());

        act("BLOCK", Map.of("reason", "SPAM", "currentPassword", PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.user.status").value("BLOCKED"))
                .andExpect(jsonPath("$.account.blockReason").value("SPAM"))
                .andExpect(jsonPath("$.account.blockedAt").isNotEmpty())
                .andExpect(jsonPath("$.devices", empty()));

        assertThat(isLoggedIn(asha)).isFalse();
        assertThat(isLoggedIn(phone)).isFalse();
        visit(link).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("SHARED_ITEM_TURNED_OFF"));
        assertThat(securityHistory()).endsWith("ACCOUNT_BLOCKED");
        assertThat(savedActions()).containsExactly(Map.of("kind", "USER_BLOCKED", "reason", "SPAM"));
    }

    /** A visitor can get the address of a download just before the block. */
    @Test
    void aBlockStopsADownloadThatHasNotStarted() throws Exception {
        String download = openSharedFile();
        String second = openSharedFile();
        mvc.perform(get(download)).andExpect(status().isOk());

        block();

        mvc.perform(get(second)).andExpect(status().is4xxClientError());
    }

    @Test
    void theUserReadsWhyInTheEmailAndAtTheLogin() throws Exception {
        act("BLOCK", Map.of("reason", "PHISHING", "note", "Fake bank page", "currentPassword", PASSWORD));

        EmailMessage email = newestEmail(1);
        assertThat(email.subject()).isEqualTo("Your account is blocked");
        assertThat(email.button()).isNull();
        assertThat(String.join(" ", email.paragraphs()))
                .contains("steal data", "help@example.com")
                // Only for the history.
                .doesNotContain("Fake bank page");

        logIn(PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_BLOCKED"))
                .andExpect(
                        jsonPath("$.detail")
                                .value(
                                        "We blocked your account, because it looks like somebody used it to steal data from"
                                                + " people. If you think this is a mistake, write to help@example.com and tell us why."));
    }

    @Test
    void afterTheBlockEverythingWorksAgain() throws Exception {
        String link = createLink(asha);
        block();

        act("UNBLOCK", Map.of("note", "The user explained it"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.account.blockReason", nullValue()));

        logIn(PASSWORD).andExpect(status().isNoContent());
        visit(link).andExpect(status().isOk());
        // The old logins stay closed.
        assertThat(isLoggedIn(asha)).isFalse();
        assertThat(newestEmail(2).subject()).isEqualTo("Your account works again");
        assertThat(securityHistory()).contains("ACCOUNT_UNBLOCKED");
        assertThat(savedActions()).last().isEqualTo(Map.of("kind", "USER_UNBLOCKED", "note", "The user explained it"));
    }

    @Test
    void onlyOneOfManyRequestsAtTheSameMomentBlocks() throws Exception {
        var answers =
                IntStream.range(0, 4)
                        .mapToObj(_ -> CompletableFuture.supplyAsync(this::statusOfBlock))
                        .toList()
                        .stream()
                        .map(CompletableFuture::join)
                        .toList();

        assertThat(answers).containsOnlyOnce(201).contains(409);
        assertThat(savedActions()).hasSize(1);
        newestEmail(1);
    }

    // The profile

    @Test
    void theAdminSeesThePhotoOnlyOfAPublicProfile() throws Exception {
        String username = randomUsername();
        chooseUsername(asha, username).andExpect(status().isOk());
        mvc.perform(multipart("/api/v1/accounts/me/photo")
                        .file(new MockMultipartFile(
                                "file", "me.png", "image/png", TestPictures.draw("png", 300, 300, Color.BLUE)))
                        .with(asha))
                .andExpect(status().isCreated());

        show().andExpect(jsonPath("$.profile.isPublic").value(false))
                .andExpect(jsonPath("$.profile.photoUrl", nullValue()));

        makeProfilePublic();
        String photo = JsonPath.read(
                textOf(show().andExpect(jsonPath("$.profile.isPublic").value(true))), "$.profile.photoUrl");
        mvc.perform(get(photo).with(admin)).andExpect(status().isOk());

        // The page of the admin can still be open.
        send(patch("/api/v1/my-profile").with(asha), Map.of("isOn", false)).andExpect(status().isOk());
        mvc.perform(get(photo).with(admin)).andExpect(status().isNotFound());
    }

    @Test
    void theAdminStopsAPublicProfileAndAllowsItAgain() throws Exception {
        String username = randomUsername();
        chooseUsername(asha, username);
        makeProfilePublic();

        act("STOP_PROFILE", Map.of("reason", "SPAM"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.profile.blockReason").value("SPAM"))
                .andExpect(jsonPath("$.possibleActions", hasItem("ALLOW_PROFILE")));
        mvc.perform(get("/api/v1/profiles/" + username)).andExpect(status().isNotFound());

        act("ALLOW_PROFILE", Map.of()).andExpect(status().isCreated());
        mvc.perform(get("/api/v1/profiles/" + username)).andExpect(status().isOk());
    }

    private void makeProfilePublic() throws Exception {
        send(patch("/api/v1/my-profile").with(asha), Map.of("isOn", true)).andExpect(status().isOk());
    }

    // The space

    @Test
    void aUserCanHaveAnOwnStorageLimit() throws Exception {
        act("CHANGE_STORAGE_LIMIT", Map.of("storageLimitBytes", 1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.files.maxBytes").value(1))
                .andExpect(jsonPath("$.files.hasOwnLimit").value(true));

        var file = new MockMultipartFile("file", "a.txt", "text/plain", "Hello".getBytes());
        mvc.perform(multipart("/api/v1/files").file(file).with(asha))
                .andExpect(jsonPath("$.code").value("YOUR_STORAGE_FULL"));

        act("CHANGE_STORAGE_LIMIT", Map.of())
                .andExpect(jsonPath("$.files.hasOwnLimit").value(false));
        mvc.perform(multipart("/api/v1/files").file(file).with(asha)).andExpect(status().isCreated());
    }

    // The password

    @ParameterizedTest
    @EnumSource(
            value = UserAction.class,
            names = {"BLOCK", "DELETE", "DELETE_FOR_GOOD"})
    void theWorstActionsNeedThePasswordOfTheAdmin(UserAction action) throws Exception {
        Map<String, String> fields = new HashMap<>(Map.of("reason", "SPAM", "note", "Spam"));
        act(action.name(), fields)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ACTION_INCOMPLETE"));

        fields.put("currentPassword", "wrong password");
        act(action.name(), fields)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));

        assertThat(isLoggedIn(asha)).isTrue();
        assertThat(savedActions()).isEmpty();
    }

    @Test
    void nobodyCanGuessThePasswordHere() throws Exception {
        for (int i = 1; i <= 10; i++) {
            act("BLOCK", Map.of("reason", "SPAM", "currentPassword", "wrong " + i));
        }

        act("BLOCK", Map.of("reason", "SPAM", "currentPassword", PASSWORD)).andExpect(status().isTooManyRequests());
    }

    /** After a wave of spam, the admin blocks many accounts one after the other. */
    @Test
    void theRightPasswordNeverReachesTheLimit() throws Exception {
        for (int i = 1; i <= 12; i++) {
            act("BLOCK", Map.of("reason", "SPAM", "currentPassword", PASSWORD)).andExpect(status().isCreated());
            act("UNBLOCK", Map.of()).andExpect(status().isCreated());
        }
    }

    // The logins

    @Test
    void logsOutOneDevice() throws Exception {
        TestUser phone = users.logInAgain(asha, "A phone");
        String phoneId = JsonPath.read(textOf(show()), "$.devices[0].id");

        act("LOG_OUT_DEVICE", Map.of("deviceId", phoneId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.devices", hasSize(1)));

        assertThat(isLoggedIn(phone)).isFalse();
        assertThat(isLoggedIn(asha)).isTrue();
        assertThat(securityHistory()).endsWith("DEVICE_LOGGED_OUT_BY_US");
        assertThat(savedActions()).containsExactly(Map.of("kind", "DEVICE_LOGGED_OUT"));

        // This device is gone already.
        assertChanged("LOG_OUT_DEVICE", Map.of("deviceId", phoneId));
    }

    @Test
    void theDeviceOfSomebodyElseStays() throws Exception {
        TestUser ravi = users.createAndLogIn();
        String device = JsonPath.read(textOf(show(ravi.id())), "$.devices[0].id");

        assertChanged("LOG_OUT_DEVICE", Map.of("deviceId", device));

        assertThat(isLoggedIn(ravi)).isTrue();
    }

    @Test
    void logsOutEverywhere() throws Exception {
        TestUser phone = users.logInAgain(asha, "A phone");

        act("LOG_OUT_EVERYWHERE", Map.of())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.devices", empty()))
                .andExpect(jsonPath("$.possibleActions", not(hasItem("LOG_OUT_EVERYWHERE"))));

        assertThat(isLoggedIn(asha)).isFalse();
        assertThat(isLoggedIn(phone)).isFalse();
        assertThat(securityHistory()).endsWith("ALL_DEVICES_LOGGED_OUT_BY_US");
        logIn(PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void sendsALinkForANewPassword() throws Exception {
        String answer = textOf(act("SEND_PASSWORD_RESET", Map.of()));

        EmailMessage email = newestEmail(1);
        assertThat(email.subject()).isEqualTo("Choose a new VeryPlace password");
        String token = email.button().address().split("#token=")[1];
        // The admin could take over the account with it.
        assertThat(answer).doesNotContain(token);

        send(post("/api/v1/auth/reset-password"), Map.of("token", token, "newPassword", "a brand new secret"))
                .andExpect(status().isNoContent());
        logIn("a brand new secret").andExpect(status().isNoContent());
        assertThat(savedActions()).containsExactly(Map.of("kind", "PASSWORD_RESET_SENT"));
    }

    // The username

    @Test
    void aBadUsernameGoesAwayForever() throws Exception {
        String bad = randomUsername();
        chooseUsername(asha, bad).andExpect(status().isOk());
        String link = createLink(asha, "trip");
        assertThat(link).isEqualTo(bad + "/trip");

        act("REMOVE_USERNAME", Map.of("username", bad, "note", "Insults somebody"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.user.username", nullValue()))
                .andExpect(jsonPath("$.account.oldUsernames", empty()));

        visit(link).andExpect(status().isNotFound());
        assertThat(newestEmail(1).subject()).isEqualTo("Choose a new username");
        assertThat(securityHistory()).endsWith("USERNAME_REMOVED");
        assertThat(savedActions())
                .containsExactly(Map.of("kind", "USERNAME_REMOVED", "username", bad, "note", "Insults somebody"));

        // Not for the user, and not for anybody else.
        for (TestUser user : List.of(asha, users.createAndLogIn())) {
            chooseUsername(user, bad)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));
            mvc.perform(get("/api/v1/username-availability")
                            .param("username", bad)
                            .with(user))
                    .andExpect(jsonPath("$.available").value(false));
        }
    }

    @Test
    void aBadPhotoGoesAway() throws Exception {
        assertChanged("REMOVE_PHOTO", Map.of());

        byte[] picture = TestPictures.draw("png", 64, 64, Color.BLUE);
        mvc.perform(multipart("/api/v1/accounts/me/photo")
                        .file(new MockMultipartFile("file", "me.png", "image/png", picture))
                        .with(asha))
                .andExpect(status().is2xxSuccessful());

        act("REMOVE_PHOTO", Map.of())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.hasPhoto").value(false));

        assertThat(newestEmail(1).subject()).isEqualTo("We removed your profile photo");
        assertThat(securityHistory()).endsWith("PHOTO_REMOVED");
        assertThat(savedActions()).containsExactly(Map.of("kind", "PHOTO_REMOVED"));
    }

    /** Also when the user has changed the username a short time ago. Otherwise nobody could use the account. */
    @Test
    void theUserChoosesANewUsernameAtOnce() throws Exception {
        String first = randomUsername();
        String bad = randomUsername();
        String next = randomUsername();
        chooseUsername(asha, first).andExpect(status().isOk());
        chooseUsername(asha, bad).andExpect(status().isOk());
        String link = createLink(asha, "trip");

        act("REMOVE_USERNAME", Map.of("username", bad)).andExpect(status().isCreated());
        chooseUsername(asha, next).andExpect(status().isOk());

        visit(link).andExpect(status().isNotFound());
        visit(link.replace(bad, next)).andExpect(status().isOk());
        // The normal rule counts again.
        chooseUsername(asha, randomUsername()).andExpect(status().isConflict());
    }

    @Test
    void anOldUsernameCanGoAwayToo() throws Exception {
        String bad = randomUsername();
        String current = randomUsername();
        chooseUsername(asha, bad);
        chooseUsername(asha, current);

        act("REMOVE_USERNAME", Map.of("username", bad))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.user.username").value(current))
                .andExpect(jsonPath("$.account.oldUsernames", empty()));

        // The user has a username, so there is nothing to do.
        noMoreEmails(0);
        assertChanged("REMOVE_USERNAME", Map.of("username", bad));
    }

    @Test
    void theUsernameOfSomebodyElseStays() throws Exception {
        TestUser ravi = users.createAndLogIn();
        String username = randomUsername();
        chooseUsername(ravi, username);

        assertChanged("REMOVE_USERNAME", Map.of("username", username));

        show(ravi.id()).andExpect(jsonPath("$.account.user.username").value(username));
    }

    // The deletion

    @Test
    void aDeletedUserCanComeBackAlone() throws Exception {
        String link = createLink(asha);

        act("DELETE", Map.of("note", "Asked for it by email", "currentPassword", PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.user.status").value("DELETED"))
                .andExpect(jsonPath("$.account.restorableUntil").isNotEmpty());

        assertThat(isLoggedIn(asha)).isFalse();
        visit(link).andExpect(status().isGone());
        assertThat(securityHistory()).endsWith("ACCOUNT_DELETED_BY_US");
        assertThat(savedActions()).containsExactly(Map.of("kind", "USER_DELETED", "note", "Asked for it by email"));

        EmailMessage email = newestEmail(1);
        assertThat(email.subject()).isEqualTo("We deleted your account");
        assertThat(String.join(" ", email.paragraphs())).doesNotContain("Asked for it");
        String token = email.button().address().split("#token=")[1];
        send(post("/api/v1/auth/restore-account"), Map.of("token", token)).andExpect(status().isNoContent());

        logIn(PASSWORD).andExpect(status().isNoContent());
        visit(link).andExpect(status().isOk());
    }

    @Test
    void deletesADeletedAccountForGood() throws Exception {
        String link = createLink(asha);
        Map<String, String> reason = Map.of("note", "Asked for it by email", "currentPassword", PASSWORD);

        act("DELETE_FOR_GOOD", reason)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USER_CHANGED"));

        act("DELETE", reason).andExpect(status().isCreated());
        act("DELETE_FOR_GOOD", reason).andExpect(status().isNoContent());

        show().andExpect(status().isNotFound());
        visit(link).andExpect(status().isNotFound());
        assertThat(savedActions())
                .extracting(action -> action.get("kind"))
                .containsExactly("USER_DELETED", "USER_DELETED_FOR_GOOD");

        act("DELETE_FOR_GOOD", reason).andExpect(status().isNotFound());
    }

    @Test
    void theAdminBringsADeletedUserBack() throws Exception {
        delete();
        String token = newestEmail(1).button().address().split("#token=")[1];

        act("RESTORE", Map.of())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.account.user.status").value("ACTIVE"));

        logIn(PASSWORD).andExpect(status().isNoContent());
        assertThat(newestEmail(2).subject()).isEqualTo("Your account is back");
        assertThat(securityHistory()).contains("ACCOUNT_RESTORED_BY_US");
        // The old link must not work for a later deletion.
        send(post("/api/v1/auth/restore-account"), Map.of("token", token)).andExpect(status().isBadRequest());
    }

    /** Otherwise a spammer could come back after 1 minute. */
    @Test
    void aBlockedUserCannotRestoreTheAccount() throws Exception {
        block();
        delete();

        EmailMessage email = newestEmail(2);
        assertThat(email.subject()).isEqualTo("We deleted your account");
        assertThat(email.button()).isNull();
        assertThat(String.join(" ", email.paragraphs())).contains("help@example.com");

        logIn(PASSWORD).andExpect(jsonPath("$.code").value("ACCOUNT_BLOCKED"));
        noMoreEmails(2);

        // The admin can, but the block stays.
        act("RESTORE", Map.of()).andExpect(jsonPath("$.account.user.status").value("BLOCKED"));
        noMoreEmails(2);
    }

    /** The link in the email of the deletion was fine before the block. */
    @Test
    void aBlockAlsoStopsTheLinkToRestore() throws Exception {
        delete();
        String token = newestEmail(1).button().address().split("#token=")[1];

        block();

        send(post("/api/v1/auth/restore-account"), Map.of("token", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESTORE_LINK"));
    }

    // What is possible

    @Test
    void theAnswerSaysWhatIsPossibleNow() throws Exception {
        show().andExpect(jsonPath(
                "$.possibleActions",
                contains(
                        "LOG_OUT_DEVICE",
                        "LOG_OUT_EVERYWHERE",
                        "SEND_PASSWORD_RESET",
                        "CHANGE_STORAGE_LIMIT",
                        "BLOCK",
                        "DELETE")));

        block();
        show().andExpect(jsonPath("$.possibleActions", contains("CHANGE_STORAGE_LIMIT", "UNBLOCK", "DELETE")));

        delete();
        show().andExpect(jsonPath("$.possibleActions", contains("UNBLOCK", "RESTORE", "DELETE_FOR_GOOD")));

        act("UNBLOCK", Map.of());
        show().andExpect(jsonPath("$.possibleActions", contains("BLOCK", "RESTORE", "DELETE_FOR_GOOD")));

        change("deleted_at = now() - interval '31 days'");
        show().andExpect(jsonPath("$.possibleActions", empty()));
    }

    @Test
    void nobodyBlocksAnAccountWithoutAConfirmedEmail() throws Exception {
        change("email_verified_at = NULL");

        show().andExpect(jsonPath("$.possibleActions", not(hasItem("BLOCK"))));
        assertChanged("BLOCK", Map.of("reason", "SPAM", "currentPassword", PASSWORD));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
                    blocked_at = now(), block_reason = 'SPAM'  | BLOCK
                    blocked_at = now(), block_reason = 'SPAM'  | SEND_PASSWORD_RESET
                    deleted_at = now()                         | SEND_PASSWORD_RESET
                    deleted_at = now()                         | DELETE
                    deleted_at = now() - interval '31 days'    | RESTORE
                    deleted_at = now() - interval '31 days'    | BLOCK
                    name = 'Asha'                              | UNBLOCK
                    name = 'Asha'                              | RESTORE
                    """)
    void refusesAnActionThatDoesNotFitAnymore(String state, String action) throws Exception {
        change(state);

        assertChanged(action, Map.of("reason", "SPAM", "note", "Spam", "currentPassword", PASSWORD));
    }

    @Test
    void refusesAnActionWithoutItsFields() throws Exception {
        List<Map<String, String>> incomplete = List.of(
                Map.of("action", "BLOCK", "currentPassword", PASSWORD),
                Map.of("action", "BLOCK", "reason", "OTHER", "currentPassword", PASSWORD),
                Map.of("action", "BLOCK", "reason", "OTHER", "note", "  ", "currentPassword", PASSWORD),
                Map.of("action", "DELETE", "currentPassword", PASSWORD),
                Map.of("action", "DELETE_FOR_GOOD", "currentPassword", PASSWORD),
                Map.of("action", "REMOVE_USERNAME"),
                Map.of("action", "LOG_OUT_DEVICE"));

        for (Map<String, String> request : incomplete) {
            send(asha.id(), request)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("ACTION_INCOMPLETE"));
        }

        send(asha.id(), Map.of()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        act("UNBLOCK", Map.of("note", "a".repeat(1001)))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        assertThat(savedActions()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(
            value = UserAction.class,
            names = {"BLOCK", "DELETE_FOR_GOOD"})
    void theAdminCannotChangeTheOwnAccount(UserAction action) throws Exception {
        send(
                        admin.id(),
                        Map.ofEntries(
                                entry("action", action.name()),
                                entry("reason", "SPAM"),
                                entry("note", "A test"),
                                entry("currentPassword", PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OWN_ACCOUNT"));

        show(admin.id())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.account.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.possibleActions", empty()));
    }

    @Test
    void saysWhenTheUserDoesNotExist() throws Exception {
        for (UserAction action : UserAction.values()) {
            send(
                            UUID.randomUUID(),
                            Map.ofEntries(
                                    entry("action", action.name()),
                                    entry("reason", "SPAM"),
                                    entry("note", "A test"),
                                    entry("username", "somebody"),
                                    entry("deviceId", UUID.randomUUID().toString()),
                                    entry("currentPassword", PASSWORD)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }
    }

    private void block() throws Exception {
        act("BLOCK", Map.of("reason", "SPAM", "currentPassword", PASSWORD)).andExpect(status().isCreated());
    }

    private int statusOfBlock() {
        try {
            return act("BLOCK", Map.of("reason", "SPAM", "currentPassword", PASSWORD))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void delete() throws Exception {
        act("DELETE", Map.of("note", "A test", "currentPassword", PASSWORD)).andExpect(status().isCreated());
    }

    /** The account is in another state than the page of the admin shows. */
    private void assertChanged(String action, Map<String, String> fields) throws Exception {
        int before = savedActions().size();

        act(action, fields)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USER_CHANGED"));

        assertThat(savedActions()).hasSize(before);
    }

    private ResultActions act(String action, Map<String, ?> fields) throws Exception {
        Map<String, Object> request = new HashMap<>(fields);
        request.put("action", action);

        return send(asha.id(), request);
    }

    private ResultActions send(UUID userId, Map<String, ?> request) throws Exception {
        return send(post("/api/v1/admin/users/" + userId + "/actions").with(admin), request);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions show() throws Exception {
        return show(asha.id());
    }

    private ResultActions show(UUID userId) throws Exception {
        return mvc.perform(get("/api/v1/admin/users/" + userId).with(admin));
    }

    private ResultActions logIn(String password) throws Exception {
        return send(post(LOG_IN), Map.of("email", asha.email(), "password", password));
    }

    private boolean isLoggedIn(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/accounts/me").with(user))
                        .andReturn()
                        .getResponse()
                        .getStatus()
                == 200;
    }

    private ResultActions chooseUsername(TestUser user, String username) throws Exception {
        return send(patch("/api/v1/accounts/me/username").with(user), Map.of("username", username));
    }

    private static String randomUsername() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    /** @return the part of the short link after "/s/" */
    private String createLink(TestUser owner) throws Exception {
        return createLink(owner, Map.of("targetUrl", "https://example.com"));
    }

    private String createLink(TestUser owner, String name) throws Exception {
        return createLink(owner, Map.of("targetUrl", "https://example.com", "name", name));
    }

    private String createLink(TestUser owner, Map<String, String> request) throws Exception {
        String answer = send(post("/api/v1/links").with(owner), request)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.<String>read(answer, "$.shortUrl").split("/s/")[1];
    }

    /** Somebody without a login opens the page of a shared item. */
    private ResultActions visit(String link) throws Exception {
        return mvc.perform(get("/api/v1/shared-items/" + link));
    }

    /** @return the address where a visitor downloads the file now */
    private String openSharedFile() throws Exception {
        var file = new MockMultipartFile("file", UUID.randomUUID() + ".txt", "text/plain", "Hello".getBytes());
        String uploaded = mvc.perform(multipart("/api/v1/files").file(file).with(asha))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String shared = send(
                        post("/api/v1/files/" + JsonPath.read(uploaded, "$.id") + "/share")
                                .with(asha),
                        Map.of())
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String code = JsonPath.<String>read(shared, "$.url").split("/s/")[1];
        String opened = send(post("/api/v1/shared-items/" + code + "/opens"), Map.of())
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(opened, "$.file.downloadUrl");
    }

    private void change(String values) {
        jdbc.sql("UPDATE accounts SET " + values + " WHERE id = ?")
                .param(asha.id())
                .update();
    }

    private List<String> securityHistory() {
        return jdbc.sql("SELECT kind FROM security_events WHERE account_id = ? ORDER BY id")
                .param(asha.id())
                .query(String.class)
                .list();
    }

    /** What the history of the admin says about this user, the oldest first. Only the fields that are not empty. */
    private List<Map<String, Object>> savedActions() {
        return jdbc.sql("""
                        SELECT kind, reason, note, username FROM admin_actions
                        WHERE account_id = ? AND admin_id = ? AND kind != 'USER_OPENED' ORDER BY id
                        """).params(asha.id(), admin.id()).query().listOfRows().stream()
                .peek(row -> row.values().removeIf(Objects::isNull))
                .toList();
    }

    /** Emails are sent in the background, so wait until this many have arrived. */
    private EmailMessage newestEmail(int count) {
        await().untilAsserted(() -> assertThat(emails.sentTo(asha.email())).hasSize(count));

        return emails.sentTo(asha.email()).getLast();
    }

    private void noMoreEmails(int count) {
        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(asha.email())).hasSize(count));
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }
}
