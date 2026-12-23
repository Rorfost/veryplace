package com.veryplace.account.internal.web;

import com.veryplace.account.internal.service.EmailVerificationService;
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
@RequestMapping("/api/v1/email-verifications")
@RequiredArgsConstructor
class EmailVerificationController {

    private static final RateLimit NEW_LINKS = new RateLimit("verification-link", 30, Duration.ofHours(1));
    private static final RateLimit CONFIRMATIONS = new RateLimit("email-confirmation", 60, Duration.ofHours(1));

    private final EmailVerificationService verifications;
    private final RateLimiter rateLimiter;

    /** Always gives the same answer, so nobody can find out who has an account. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    void sendNewLink(@Valid @RequestBody CreateEmailVerificationRequest request, HttpServletRequest http) {
        rateLimiter.check(NEW_LINKS, ClientAddress.of(http));

        verifications.requestNewLink(request.email());
    }

    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirm(@Valid @RequestBody ConfirmEmailRequest request, HttpServletRequest http) {
        rateLimiter.check(CONFIRMATIONS, ClientAddress.of(http));

        verifications.confirm(request.token(), request.password());
    }
}
