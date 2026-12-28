package com.veryplace.account.internal.google;

import com.veryplace.common.ClientAddress;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;

/** Runs before every step of the login. Each step saves something or asks Google, so it needs a limit. */
@RequiredArgsConstructor
class GoogleLoginGuard extends OncePerRequestFilter {

    // As high as for the login with a password, because many people can share one address.
    private static final RateLimit STARTS = new RateLimit("google-login", 100, Duration.ofHours(1));
    private static final RateLimit CALLBACKS = new RateLimit("google-login-callback", 100, Duration.ofHours(1));

    private final GoogleLoginProperties properties;
    private final RateLimiter rateLimiter;
    private final GoogleLoginPages pages;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (!properties.isOn()) {
            pages.openLogin(response, GoogleLoginProblem.GOOGLE_LOGIN_OFF, GoogleLoginAttempts.nextPage(request));
            return;
        }

        boolean isCallback = request.getRequestURI().endsWith(GoogleLoginConfiguration.CALLBACK);

        if (!rateLimiter.tryOnce(isCallback ? CALLBACKS : STARTS, ClientAddress.of(request))) {
            pages.openLogin(response, GoogleLoginProblem.TOO_MANY_REQUESTS, GoogleLoginAttempts.nextPage(request));
            return;
        }

        chain.doFilter(request, response);
    }
}
