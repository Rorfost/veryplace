package com.veryplace.account.internal.web;

import com.veryplace.account.internal.service.LoginService;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.LoginSessions;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A session is one login on one browser. */
@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
class SessionController {

    /** High enough for a college or an office, where many people share one address. */
    private static final RateLimit LOGINS_FROM_ONE_ADDRESS = new RateLimit("login", 100, Duration.ofHours(1));

    /**
     * Stops someone who guesses the password of one account. It counts the email together with the address. With the
     * email alone, a stranger could lock the owner out.
     */
    private static final RateLimit LOGINS_WITH_ONE_EMAIL = new RateLimit("login-email", 10, Duration.ofMinutes(15));

    private final LoginService login;
    private final LoginSessions sessions;
    private final RateLimiter rateLimiter;

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logIn(@Valid @RequestBody LogInRequest request, HttpServletRequest http, HttpServletResponse response) {
        String address = ClientAddress.of(http);
        rateLimiter.check(LOGINS_FROM_ONE_ADDRESS, address);
        rateLimiter.check(LOGINS_WITH_ONE_EMAIL, request.email().toLowerCase(Locale.ROOT) + " " + address);

        UUID accountId = login.checkPassword(request.email(), request.password());

        sessions.start(accountId, request.keepLoggedIn(), http, response);
    }

    /** Also works when the login has already ended, so the user never sees an error here. */
    @DeleteMapping("/current")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logOut(HttpServletRequest http, HttpServletResponse response) {
        sessions.end(http, response);
    }
}
