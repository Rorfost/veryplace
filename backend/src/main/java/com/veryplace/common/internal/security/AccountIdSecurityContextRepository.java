package com.veryplace.common.internal.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpRequestResponseHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;

/**
 * Tells Spring Security who is logged in.
 *
 * <p>The session holds only the account ID, as text. By default, Spring saves its own Java objects there. After an
 * update of Spring they may be unreadable, and every logged-in user would get an error.
 */
class AccountIdSecurityContextRepository implements SecurityContextRepository {

    /** Spring Session also copies this value to {@code principal_name}, so we can find all logins of an account. */
    private static final String ACCOUNT_ID = FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME;

    static void saveAccountId(HttpSession session, UUID accountId) {
        session.setAttribute(ACCOUNT_ID, accountId.toString());
    }

    // Spring marks this method as old, but the newer one still calls it.
    @Override
    @SuppressWarnings("deprecation")
    public SecurityContext loadContext(HttpRequestResponseHolder holder) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();

        findAccountId(holder.getRequest())
                .ifPresent(accountId -> context.setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(accountId, null, List.of())));

        return context;
    }

    @Override
    public boolean containsContext(HttpServletRequest request) {
        return findAccountId(request).isPresent();
    }

    /** Never save what Spring Security found out by itself, such as the ID of a Google user. It is not our ID. */
    @Override
    public void saveContext(SecurityContext context, HttpServletRequest request, HttpServletResponse response) {
        throw new UnsupportedOperationException("Use LoginSessions to log a user in");
    }

    private static Optional<UUID> findAccountId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null || !(session.getAttribute(ACCOUNT_ID) instanceof String accountId)) {
            return Optional.empty();
        }

        try {
            return Optional.of(UUID.fromString(accountId));
        } catch (IllegalArgumentException exception) {
            // Saved by another version of the app. The user only has to log in again.
            return Optional.empty();
        }
    }
}
