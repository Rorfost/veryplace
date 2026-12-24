package com.veryplace.account.internal.verification;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
class EmailVerificationController {

    private static final RateLimit NEW_LINKS = new RateLimit("verification-link", 30, Duration.ofHours(1));
    private static final RateLimit CONFIRMATIONS = new RateLimit("email-confirmation", 60, Duration.ofHours(1));

    private final EmailVerificationService verifications;
    private final RateLimiter rateLimiter;

    /** Always gives the same answer, so nobody can find out who has an account. */
    @Operation(
            summary = "Send a new link to confirm the email",
            description =
                    "Sends at most one link per minute. The answer is the same when no account waits for confirmation.")
    @ApiErrors(TooManyRequestsException.class)
    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void resendVerification(@Valid @RequestBody ResendVerificationRequest request, HttpServletRequest http) {
        rateLimiter.check(NEW_LINKS, ClientAddress.of(http));

        verifications.requestNewLink(request.email());
    }

    @Operation(
            summary = "Confirm the email",
            description =
                    "Needs the code from the link and the password from the last sign-up. It does not log the user in.")
    @ApiErrors({InvalidVerificationLinkException.class, WrongPasswordException.class, TooManyRequestsException.class})
    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyEmail(@Valid @RequestBody VerifyEmailRequest request, HttpServletRequest http) {
        rateLimiter.check(CONFIRMATIONS, ClientAddress.of(http));

        verifications.confirm(request.token(), request.password());
    }
}
