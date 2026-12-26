package com.veryplace.account;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/** Creates users for tests. Each one is new, so tests cannot disturb each other. */
@TestComponent
public class TestUsers {

    public static final String PASSWORD = "correct horse battery";

    private final MockMvc mvc;
    private final JdbcClient jdbc;
    private final String passwordHash;

    TestUsers(MockMvc mvc, JdbcClient jdbc, PasswordEncoder passwordEncoder) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        // Hashing is slow, so all users share one hash.
        this.passwordHash = passwordEncoder.encode(PASSWORD);
    }

    /** Uses the real login, so the tests also notice when the login itself gives the wrong user. */
    public TestUser createAndLogIn() throws Exception {
        return createAndLogIn("A test");
    }

    /** @param userAgent the text that a browser sends about itself */
    public TestUser createAndLogIn(String userAgent) throws Exception {
        var email = UUID.randomUUID() + "@example.com";

        var id = jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Test user', ?, now()) RETURNING id
                        """).params(email, passwordHash).query(UUID.class).single();

        return logIn(id, email, userAgent);
    }

    /** The same user on one more device. */
    public TestUser logInAgain(TestUser user, String userAgent) throws Exception {
        return logIn(user.id(), user.email(), userAgent);
    }

    private TestUser logIn(UUID id, String email, String userAgent) throws Exception {
        var session = mvc.perform(post("/api/v1/auth/login")
                        .with(csrf().asHeader())
                        .header("User-Agent", userAgent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, PASSWORD)))
                .andReturn()
                .getResponse()
                .getCookie("__Host-session");

        return new TestUser(id, email, session);
    }
}
