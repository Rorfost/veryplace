package com.veryplace.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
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

    /**
     * Gives this browser a new login that lasts as long as the one before. Use it after {@link #endAll}, when the user
     * should stay logged in here.
     */
    void renew(UUID accountId, HttpServletRequest request, HttpServletResponse response);

    /** All logins of this account that still work. This browser is first, then the ones that were used last. */
    List<LoginSession> findAll(UUID accountId, HttpServletRequest request);

    /** Logs the user out on this browser. Does nothing when nobody is logged in. */
    void end(HttpServletRequest request, HttpServletResponse response);

    /**
     * Logs the user out on one browser.
     *
     * @param sessionId the ID from {@link LoginSession}
     * @return false when this account has no such login
     */
    boolean endOne(UUID accountId, UUID sessionId);

    /**
     * Logs the user out on all browsers, but not on this one.
     *
     * @return false when there was no other login
     */
    boolean endOthers(UUID accountId, HttpServletRequest request);

    /**
     * Logs the user out on all browsers and devices, for example after a new password.
     *
     * <p>Works inside the transaction of the caller. If that one fails, the user stays logged in.
     */
    void endAll(UUID accountId);

    /** How many accounts have a login that still works. Two devices of one user count once. */
    long countAccounts();
}
