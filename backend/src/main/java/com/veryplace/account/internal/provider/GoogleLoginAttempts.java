package com.veryplace.account.internal.provider;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

/**
 * Remembers a login while the user is on Google's page. When the user comes back, this shows that the same browser
 * started it.
 *
 * <p>Also remembers the choice to stay logged in, because Google does not send it back.
 */
class GoogleLoginAttempts implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final Duration TIME_TO_FINISH = Duration.ofMinutes(10);

    private static final String KEEP_LOGGED_IN = "keepLoggedIn";
    private static final String CHOICE = GoogleLoginAttempts.class.getName() + "." + KEEP_LOGGED_IN;

    private final HttpSessionOAuth2AuthorizationRequestRepository attempts =
            new HttpSessionOAuth2AuthorizationRequestRepository();

    /** Only for the request in which the user comes back. */
    static boolean wantsToStayLoggedIn(HttpServletRequest request) {
        return request.getAttribute(CHOICE) != null;
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        return attempts.loadAuthorizationRequest(request);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest attempt, HttpServletRequest request, HttpServletResponse response) {

        HttpSession session = request.getSession();

        // Keep the normal time when someone is already logged in on this browser.
        if (session.isNew()) {
            session.setMaxInactiveInterval((int) TIME_TO_FINISH.toSeconds());
        }

        attempts.saveAuthorizationRequest(attempt, request, response);

        boolean keepLoggedIn = "true".equals(request.getParameter(KEEP_LOGGED_IN));
        // Null removes the choice of an earlier try.
        session.setAttribute(CHOICE, keepLoggedIn ? "true" : null);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request, HttpServletResponse response) {

        OAuth2AuthorizationRequest attempt = attempts.removeAuthorizationRequest(request, response);

        if (attempt != null) {
            HttpSession session = request.getSession();
            request.setAttribute(CHOICE, session.getAttribute(CHOICE));
            session.removeAttribute(CHOICE);
        }

        return attempt;
    }
}
