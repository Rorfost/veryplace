package com.veryplace.account;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * A user who is really logged in. Send a request as this user with {@code get("/api/v1/notes").with(asha)}.
 *
 * <p>The request also gets the CSRF token, like every request of our frontend.
 */
public record TestUser(UUID id, String email, Cookie session) implements RequestPostProcessor {

    @Override
    public MockHttpServletRequest postProcessRequest(MockHttpServletRequest request) {
        request.setCookies(session);

        return SecurityMockMvcRequestPostProcessors.csrf().asHeader().postProcessRequest(request);
    }
}
