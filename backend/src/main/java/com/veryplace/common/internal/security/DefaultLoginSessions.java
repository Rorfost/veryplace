package com.veryplace.common.internal.security;

import com.veryplace.common.LoginSessions;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DefaultLoginSessions implements LoginSessions {

    private final CsrfTokenRepository csrfTokens;
    private final JdbcClient jdbc;

    @Override
    public void start(UUID accountId, boolean keepLoggedIn, HttpServletRequest request, HttpServletResponse response) {

        // Always use a new session. An attacker could know the ID of the old one, and it could hold data of another
        // user of this browser.
        endSession(request);
        HttpSession session = request.getSession();

        AccountIdSecurityContextRepository.saveAccountId(session, accountId);

        if (keepLoggedIn) {
            session.setMaxInactiveInterval((int) SessionCookie.LONG_LOGIN.toSeconds());
            SessionCookie.keepAfterBrowserCloses(request);
        }

        replaceCsrfToken(request, response);
    }

    @Override
    public void end(HttpServletRequest request, HttpServletResponse response) {
        endSession(request);
        replaceCsrfToken(request, response);
    }

    // Spring Session can also delete them, but always in a transaction of its own.
    @Override
    public void endAll(UUID accountId) {
        jdbc.sql("DELETE FROM spring_session WHERE principal_name = ?")
                .param(accountId.toString())
                .update();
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
