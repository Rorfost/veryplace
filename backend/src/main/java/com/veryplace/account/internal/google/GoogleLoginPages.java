package com.veryplace.account.internal.google;

import com.veryplace.common.FrontendProperties;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/**
 * Opens our login page after a login with Google. The browser waits for a page, not for JSON.
 *
 * <p>When the login worked, that page sends the user on to {@code next}. Anyone can write that address, and the login
 * page checks it. Never open it from here.
 */
@RequiredArgsConstructor
class GoogleLoginPages {

    private final FrontendProperties frontend;

    /** @param next the page that the user wanted to open, or null */
    void openAfterLogin(HttpServletResponse response, String next) throws IOException {
        openLogin(response, null, next);
    }

    /** @param next the page that the user wanted to open, or null */
    void openLogin(HttpServletResponse response, GoogleLoginProblem problem, String next) throws IOException {
        String address = UriComponentsBuilder.fromUriString(frontend.addressOf("/login"))
                .queryParamIfPresent("error", Optional.ofNullable(problem))
                .queryParamIfPresent(
                        "next", Optional.ofNullable(next).map(page -> UriUtils.encode(page, StandardCharsets.UTF_8)))
                .build(true)
                .toUriString();

        response.sendRedirect(address);
    }
}
