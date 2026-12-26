package com.veryplace.admin.internal.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.admin.TestAdmin;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

/** That other users see nothing of the admin area is in {@code OwnershipTests}, for every address. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, TestAdmin.class})
@SpringBootTest
@AutoConfigureMockMvc
class AdminAccessControllerTests {

    private static final String ACCESS = "/api/v1/admin/access";

    /** Nothing is there. An open area says so, and a locked one does not. */
    private static final String SOMEWHERE_INSIDE = "/api/v1/admin/nothing";

    private static final RateLimit WRONG_TRIES = new RateLimit("admin-login", 20, Duration.ofDays(1));

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    TestAdmin admins;

    @Autowired
    RateLimiter rateLimiter;

    TestUser admin;

    @BeforeEach
    void createAdmin() throws Exception {
        admin = users.createAdminAndLogIn();
    }

    @Test
    void opensWithThePasswordAndACode() throws Exception {
        showAccess(admin).andExpect(jsonPath("$.openUntil").isEmpty());
        assertLocked(admin);

        String answer = admins.open(admin, TestUsers.PASSWORD, TestAdmin.currentCode())
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(Instant.parse(JsonPath.read(answer, "$.openUntil")))
                .isCloseTo(Instant.now().plus(Duration.ofMinutes(30)), within(1, ChronoUnit.MINUTES));
    }

    /** Somebody who has stolen the old login must not get into the area together with the admin. */
    @Test
    void opensOnlyForANewLoginOfThisBrowser() throws Exception {
        TestUser phone = users.logInAgain(admin, "A phone");
        TestUser opened = open(admin);

        assertOpen(opened);
        assertLocked(phone);
        showAccess(admin).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({"correct horse battery, 000000", "wrong, right", "wrong, 000000"})
    void neverSaysWhatWasWrong(String password, String code) throws Exception {
        String usedCode = code.equals("right") ? TestAdmin.currentCode() : code;

        admins.open(admin, password, usedCode)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_ADMIN_LOGIN"));

        assertLocked(admin);
    }

    @Test
    void acceptsEachCodeOnlyOnce() throws Exception {
        String code = TestAdmin.currentCode();
        TestUser opened = open(admin, code);

        admins.open(opened, TestUsers.PASSWORD, code)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_ADMIN_LOGIN"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"{}", "{\"password\": \"\", \"code\": \"123456\"}", "{\"password\": \"a\", \"code\": \"12345a\"}"
            })
    void needsBothFields(String body) throws Exception {
        mvc.perform(post(ACCESS)
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void stopsSomebodyWhoGuessesCodes() throws Exception {
        for (int i = 0; i < 20; i++) {
            assertThat(rateLimiter.tryOnce(WRONG_TRIES, admin.id().toString())).isTrue();
        }

        admins.open(admin, TestUsers.PASSWORD, TestAdmin.currentCode()).andExpect(status().isTooManyRequests());
    }

    @Test
    void aRightTryDoesNotCount() throws Exception {
        open(admin);

        for (int i = 0; i < 20; i++) {
            assertThat(rateLimiter.tryOnce(WRONG_TRIES, admin.id().toString())).isTrue();
        }
    }

    @Test
    void locksOnlyTheAreaAndNotTheLogin() throws Exception {
        TestUser opened = open(admin);

        mvc.perform(delete(ACCESS).with(opened)).andExpect(status().isNoContent());

        assertLocked(opened);
        showAccess(opened)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openUntil").isEmpty());
    }

    /** Every request asks again, so nobody stays the admin until the end of a login. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "email = id || '@example.com'",
                "email_verified_at = NULL",
                "deleted_at = now()",
            })
    void anotherAccountIsNeverTheAdmin(String change) throws Exception {
        TestUser opened = open(admin);
        jdbc.sql("UPDATE accounts SET " + change + " WHERE id = ?")
                .param(admin.id())
                .update();

        mvc.perform(get(SOMEWHERE_INSIDE).with(opened)).andExpect(status().isNotFound());
        showAccess(opened).andExpect(status().isNotFound());
    }

    @Test
    void theAdminSeesEveryOpeningInTheSecurityHistory() throws Exception {
        TestUser opened = open(admin);

        mvc.perform(get("/api/v1/accounts/me/security-events").with(opened))
                .andExpect(jsonPath("$.items[0].kind").value("ADMIN_AREA_OPENED"));
    }

    @Test
    void theAccountSaysWhoTheAdminIs() throws Exception {
        mvc.perform(get("/api/v1/accounts/me").with(admin))
                .andExpect(jsonPath("$.isAdmin").value(true));
        mvc.perform(get("/api/v1/accounts/me").with(users.createAndLogIn()))
                .andExpect(jsonPath("$.isAdmin").value(false));
    }

    private TestUser open(TestUser user) throws Exception {
        return open(user, TestAdmin.currentCode());
    }

    private TestUser open(TestUser user, String code) throws Exception {
        var newLogin = admins.open(user, TestUsers.PASSWORD, code)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("__Host-session");

        return new TestUser(user.id(), user.email(), newLogin);
    }

    private ResultActions showAccess(TestUser user) throws Exception {
        return mvc.perform(get(ACCESS).with(user));
    }

    private void assertLocked(TestUser user) throws Exception {
        mvc.perform(get(SOMEWHERE_INSIDE).with(user))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ADMIN_LOCKED"));
    }

    private void assertOpen(TestUser user) throws Exception {
        mvc.perform(get(SOMEWHERE_INSIDE).with(user))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
