package com.veryplace.common.internal.security;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

import com.veryplace.common.AdminAccess;
import com.veryplace.common.AdminLockedException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Protects all addresses of the admin area in one place, also the ones that we add later.
 *
 * <p>Other users get the same answer as for an address that does not exist. It runs after the check of the login.
 */
@RequiredArgsConstructor
class AdminAreaFilter extends OncePerRequestFilter {

    private static final RequestMatcher ADMIN_AREA = pathPattern("/api/v1/admin/**");

    /** Opens and locks the area, so it also works while the area is locked. */
    private static final RequestMatcher LOCK = pathPattern("/api/v1/admin/access");

    private final AdminAccess admins;
    private final HandlerExceptionResolver errors;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !ADMIN_AREA.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (!isFromTheAdmin()) {
            refuse(
                    request,
                    response,
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "This address does not exist."));
        } else if (!LOCK.matches(request) && !admins.isUnlocked(request)) {
            refuse(request, response, new AdminLockedException());
        } else {
            chain.doFilter(request, response);
        }
    }

    private boolean isFromTheAdmin() {
        Authentication login = SecurityContextHolder.getContext().getAuthentication();

        return login != null && login.getPrincipal() instanceof UUID accountId && admins.isAdmin(accountId);
    }

    /** Our normal error handler writes the answer, so it looks like every other error. */
    private void refuse(HttpServletRequest request, HttpServletResponse response, ErrorResponseException error)
            throws IOException {

        if (errors.resolveException(request, response, null, error) == null) {
            response.sendError(error.getStatusCode().value());
        }
    }
}
