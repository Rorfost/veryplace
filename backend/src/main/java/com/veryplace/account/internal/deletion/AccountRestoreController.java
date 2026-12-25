package com.veryplace.account.internal.deletion;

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
class AccountRestoreController {

    private static final RateLimit RESTORES = new RateLimit("account-restore", 60, Duration.ofHours(1));

    private final AccountRestoreService restores;
    private final RateLimiter rateLimiter;

    /** Does not log the user in. The email proves who they are, but the login has its own rules. */
    @Operation(
            summary = "Restore a deleted account",
            description = "Needs the code from the link. The user can log in again after this.")
    @ApiErrors({InvalidRestoreLinkException.class, TooManyRequestsException.class})
    @PostMapping("/restore-account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void restoreAccount(@Valid @RequestBody RestoreAccountRequest request, HttpServletRequest http) {
        rateLimiter.check(RESTORES, ClientAddress.of(http));
        restores.restore(request.token());
    }
}
