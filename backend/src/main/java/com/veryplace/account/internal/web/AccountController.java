package com.veryplace.account.internal.web;

import com.veryplace.account.internal.service.RegistrationService;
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
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
class AccountController {

    private static final RateLimit SIGN_UPS = new RateLimit("sign-up", 30, Duration.ofHours(1));

    private final RegistrationService registration;
    private final RateLimiter rateLimiter;

    /** The answer is empty on purpose, and the same for a used email. See {@link RegistrationService#register}. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    void createAccount(@Valid @RequestBody CreateAccountRequest request, HttpServletRequest http) {
        rateLimiter.check(SIGN_UPS, ClientAddress.of(http));

        registration.register(request.email(), request.name(), request.password());
    }
}
