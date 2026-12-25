package com.veryplace.account.internal.username;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class UsernameController {

    /** The page checks while the user types, so one user needs many. It still stops someone who collects usernames. */
    private static final RateLimit CHECKS = new RateLimit("username-check", 100, Duration.ofMinutes(10));

    private static final RateLimit CHANGES = new RateLimit("username-change", 20, Duration.ofHours(1));

    private final UsernameService usernames;
    private final RateLimiter rateLimiter;

    @Operation(
            summary = "Show the username of the user who is logged in",
            description = "Also gives a suggestion before the first choice, and says when the next change is possible.")
    @GetMapping("/accounts/me/username")
    UsernameResponse showMyUsername(@AuthenticationPrincipal UUID accountId) {
        return usernames.show(accountId);
    }

    @Operation(
            summary = "Choose or change the username",
            description =
                    "The first choice is always possible, and a new username once every 30 days. An old one stays with"
                            + " the user forever. The user can take the last one back at any time.")
    @ApiErrors({UsernameTakenException.class, UsernameChangedRecentlyException.class, TooManyRequestsException.class})
    @PatchMapping("/accounts/me/username")
    UsernameResponse changeMyUsername(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody UsernameRequest request) {
        rateLimiter.check(CHANGES, accountId.toString());
        usernames.choose(accountId, request.username());

        return usernames.show(accountId);
    }

    @Operation(
            summary = "Check if a username is free",
            description = "Does not say why a username is not free. The own username of the user counts as free.")
    @ApiErrors(TooManyRequestsException.class)
    @GetMapping("/username-availability")
    UsernameAvailabilityResponse checkUsername(
            @AuthenticationPrincipal UUID accountId, @Valid UsernameRequest request) {
        rateLimiter.check(CHECKS, accountId.toString());

        return new UsernameAvailabilityResponse(usernames.isAvailable(accountId, request.username()));
    }
}
