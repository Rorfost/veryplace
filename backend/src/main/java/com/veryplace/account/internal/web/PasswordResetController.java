package com.veryplace.account.internal.web;

import com.veryplace.account.internal.service.PasswordResetService;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/password-resets")
@RequiredArgsConstructor
class PasswordResetController {

    private static final RateLimit NEW_LINKS = new RateLimit("password-reset-link", 30, Duration.ofHours(1));
    private static final RateLimit RESETS = new RateLimit("password-reset", 60, Duration.ofHours(1));

    private final PasswordResetService resets;
    private final RateLimiter rateLimiter;

    /** Always gives the same answer, so nobody can find out who has an account. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    void sendLink(@Valid @RequestBody CreatePasswordResetRequest request, HttpServletRequest http) {
        rateLimiter.check(NEW_LINKS, ClientAddress.of(http));

        resets.requestLink(request.email());
    }

    /** Does not log the user in. They do that next, with the new password. */
    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@Valid @RequestBody ResetPasswordRequest request, HttpServletRequest http) {
        rateLimiter.check(RESETS, ClientAddress.of(http));

        resets.reset(request.token(), request.newPassword());
    }
}
