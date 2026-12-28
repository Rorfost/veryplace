package com.veryplace.common.internal.security;

import com.veryplace.common.Browser;
import com.veryplace.common.LoginSession;
import com.veryplace.common.LoginSessions;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DefaultLoginSessions implements LoginSessions {

    private static final String BROWSER = "browser";
    private static final String SYSTEM = "system";

    private final CsrfTokenRepository csrfTokens;
    private final FindByIndexNameSessionRepository<? extends Session> savedSessions;
    private final JdbcClient jdbc;

    @Override
    public void start(UUID accountId, boolean keepLoggedIn, HttpServletRequest request, HttpServletResponse response) {

        // Always use a new session. An attacker could know the ID of the old one, and it could hold data of another
        // user of this browser.
        endSession(request);
        HttpSession session = request.getSession();

        AccountIdSecurityContextRepository.saveAccountId(session, accountId);
        saveBrowser(session, request);

        if (keepLoggedIn) {
            session.setMaxInactiveInterval((int) SessionCookie.LONG_LOGIN.toSeconds());
            SessionCookie.keepAfterBrowserCloses(request);
        }

        replaceCsrfToken(request, response);
    }

    @Override
    public void renew(UUID accountId, HttpServletRequest request, HttpServletResponse response) {
        boolean keepLoggedIn = request.getSession().getMaxInactiveInterval() == SessionCookie.LONG_LOGIN.toSeconds();

        start(accountId, keepLoggedIn, request, response);
    }

    @Override
    public List<LoginSession> findAll(UUID accountId, HttpServletRequest request) {
        String currentId = request.getSession().getId();
        Map<String, UUID> publicIds = findPublicIds(accountId);

        return savedSessions.findByPrincipalName(accountId.toString()).values().stream()
                .filter(session -> !session.isExpired() && publicIds.containsKey(session.getId()))
                .map(session -> new LoginSession(
                        publicIds.get(session.getId()),
                        session.getAttribute(BROWSER),
                        session.getAttribute(SYSTEM),
                        session.getLastAccessedTime(),
                        session.getId().equals(currentId)))
                .sorted(Comparator.comparing(LoginSession::isCurrent)
                        .thenComparing(LoginSession::lastUsedAt)
                        .reversed())
                .toList();
    }

    @Override
    public void end(HttpServletRequest request, HttpServletResponse response) {
        endSession(request);
        replaceCsrfToken(request, response);
    }

    @Override
    public boolean endOne(UUID accountId, UUID sessionId) {
        int ended = jdbc.sql("DELETE FROM spring_session WHERE principal_name = ? AND primary_id = ?")
                .params(accountId.toString(), sessionId.toString())
                .update();

        return ended > 0;
    }

    @Override
    public boolean endOthers(UUID accountId, HttpServletRequest request) {
        int ended = jdbc.sql("DELETE FROM spring_session WHERE principal_name = ? AND session_id <> ?")
                .params(accountId.toString(), request.getSession().getId())
                .update();

        return ended > 0;
    }

    // Spring Session can also delete them, but always in a transaction of its own.
    @Override
    public void endAll(UUID accountId) {
        jdbc.sql("DELETE FROM spring_session WHERE principal_name = ?")
                .param(accountId.toString())
                .update();
    }

    // Spring Session deletes old logins only from time to time.
    @Override
    public long countAccounts() {
        return jdbc.sql("SELECT count(DISTINCT principal_name) FROM spring_session WHERE expiry_time > ?")
                .param(System.currentTimeMillis())
                .query(Long.class)
                .single();
    }

    /**
     * The ID in the cookie is a secret, because whoever knows it is logged in. Spring Session gives every row a second
     * ID that opens nothing, but we can read it only from the table.
     */
    private Map<String, UUID> findPublicIds(UUID accountId) {
        return jdbc
                .sql("SELECT session_id, primary_id FROM spring_session WHERE principal_name = ?")
                .param(accountId.toString())
                .query((row, _) -> Map.entry(row.getString("session_id"), UUID.fromString(row.getString("primary_id"))))
                .list()
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /** Only the two names, for the list of devices. The full text says more about the device than we need. */
    private static void saveBrowser(HttpSession session, HttpServletRequest request) {
        Browser browser = Browser.of(request);

        session.setAttribute(BROWSER, browser.name());
        session.setAttribute(SYSTEM, browser.system());
    }

    private static void endSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }
    }

    // Someone may have seen the old token before the login, for example on a shared computer.
    private void replaceCsrfToken(HttpServletRequest request, HttpServletResponse response) {
        csrfTokens.saveToken(csrfTokens.generateToken(request), request, response);
    }
}
