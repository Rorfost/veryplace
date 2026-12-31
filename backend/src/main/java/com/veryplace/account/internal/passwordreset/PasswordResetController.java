package com.veryplace.account.internal.passwordreset;

import com.veryplace.account.internal.shared.LeakedPasswordException;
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
class PasswordResetController {

    private static final RateLimit NEW_LINKS = new RateLimit("password-reset-link", 30, Duration.ofHours(1));
    private static final RateLimit RESETS = new RateLimit("password-reset", 60, Duration.ofHours(1));

    private final PasswordResetService resets;
    private final RateLimiter rateLimiter;

    /** The answer shows if there is an account, so the limit stops people who try many emails. */
    @Operation(
            summary = "Send a link to choose a new password",
            description = "Sends the link only to the email of the account, and at most one per minute.")
    @ApiErrors({NoAccountException.class, TooManyRequestsException.class})
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request, HttpServletRequest http) {
        rateLimiter.check(NEW_LINKS, ClientAddress.of(http));

        resets.requestLink(request.email());
    }

    /** Does not log the user in. They do that next, with the new password. */
    @Operation(
            summary = "Choose a new password",
            description = "Needs the code from the link. It logs the user out on all devices and confirms the email.")
    @ApiErrors({InvalidResetLinkException.class, LeakedPasswordException.class, TooManyRequestsException.class})
    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@Valid @RequestBody ResetPasswordRequest request, HttpServletRequest http) {
        rateLimiter.check(RESETS, ClientAddress.of(http));

        resets.reset(request.token(), request.newPassword());
    }
}
