package com.veryplace.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;

/**
 * Starts and ends logins. Every way to log in must use it, and only after it is sure who the user is.
 *
 * <p>A controller gets the ID of the logged-in account with {@code @AuthenticationPrincipal UUID accountId}.
 */
public interface LoginSessions {

    /**
     * Logs the user in on this browser. An older login on it ends first.
     *
     * @param keepLoggedIn true for 30 days. False until the browser closes, or after 1 day without use.
     */
    void start(UUID accountId, boolean keepLoggedIn, HttpServletRequest request, HttpServletResponse response);

    /** Logs the user out on this browser. Does nothing when nobody is logged in. */
    void end(HttpServletRequest request, HttpServletResponse response);

    /**
     * Logs the user out on all browsers and devices, for example after a new password.
     *
     * <p>Works inside the transaction of the caller. If that one fails, the user stays logged in.
     */
    void endAll(UUID accountId);
}
