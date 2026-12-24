package com.veryplace.account.internal.google;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.util.List;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

/**
 * Remembers a login while the user is on Google's page. When the user comes back, this shows that the same browser
 * started it.
 *
 * <p>Also remembers what the login page sent with it, because Google does not send it back.
 */
class GoogleLoginAttempts implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final Duration TIME_TO_FINISH = Duration.ofMinutes(10);

    private static final String KEEP_LOGGED_IN = "keepLoggedIn";
    private static final String NEXT = "next";
    private static final List<String> CHOICES = List.of(KEEP_LOGGED_IN, NEXT);

    private final HttpSessionOAuth2AuthorizationRequestRepository attempts =
            new HttpSessionOAuth2AuthorizationRequestRepository();

    /** Only for the request in which the user comes back. */
    static boolean wantsToStayLoggedIn(HttpServletRequest request) {
        return "true".equals(request.getAttribute(savedName(KEEP_LOGGED_IN)));
    }

    /**
     * The page that the user wanted to open, or null. Anyone can write this address, so never trust it.
     *
     * <p>When the login did not even start, it is still in the address of the request.
     */
    static String nextPage(HttpServletRequest request) {
        return request.getAttribute(savedName(NEXT)) instanceof String next ? next : request.getParameter(NEXT);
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

        // A choice that is missing removes the one of an earlier try.
        CHOICES.forEach(choice -> session.setAttribute(savedName(choice), request.getParameter(choice)));
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request, HttpServletResponse response) {

        OAuth2AuthorizationRequest attempt = attempts.removeAuthorizationRequest(request, response);

        if (attempt != null) {
            HttpSession session = request.getSession();

            for (String choice : CHOICES) {
                request.setAttribute(savedName(choice), session.getAttribute(savedName(choice)));
                session.removeAttribute(savedName(choice));
            }
        }

        return attempt;
    }

    private static String savedName(String choice) {
        return GoogleLoginAttempts.class.getName() + "." + choice;
    }
}
