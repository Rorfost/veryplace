package com.veryplace.common.internal.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lets only our own website use the backend. At some hosts, everybody can reach the address of the backend. Without
 * this, anyone could go around the website and make up the address that our limits count.
 *
 * <p>It runs before everything else, so a stranger costs us no session and no question to the database.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@EnableConfigurationProperties(FrontendSecretProperties.class)
@RequiredArgsConstructor
class FrontendOnlyFilter extends OncePerRequestFilter {

    /** The same name as in "ask-backend.ts" and "vercel.json" of the website. */
    private static final String SECRET_HEADER = "X-Frontend-Secret";

    /** The host asks here if the server is up. The answer has no details. */
    private static final String HEALTH = "/actuator/health";

    private final FrontendSecretProperties secret;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !secret.isOn() || HEALTH.equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (secret.isRight(request.getHeader(SECRET_HEADER))) {
            chain.doFilter(new RequestOfVisitor(request), response);
        } else {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    /** Has the network address of the visitor, and not the one of our website. */
    private static final class RequestOfVisitor extends HttpServletRequestWrapper {

        RequestOfVisitor(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String getRemoteAddr() {
            String addresses = getHeader("X-Forwarded-For");

            if (addresses == null || addresses.isBlank()) {
                return super.getRemoteAddr();
            }

            // Our website writes the first one. The servers on the way to us add theirs after it.
            return addresses.split(",", 2)[0].strip();
        }
    }
}
