package com.veryplace.account.internal.signup;

import com.veryplace.account.internal.shared.LeakedPasswordException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.controls.AppSwitch;
import com.veryplace.controls.AppSwitches;
import com.veryplace.controls.SwitchedOffException;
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
class SignUpController {

    private static final RateLimit SIGN_UPS = new RateLimit("sign-up", 30, Duration.ofHours(1));

    private final SignUpService signUps;
    private final RateLimiter rateLimiter;
    private final AppSwitches switches;

    /** The answer is empty on purpose, and the same for a used email. See {@link SignUpService#signUp}. */
    @Operation(
            summary = "Sign up",
            description =
                    "Creates an account and sends a link to confirm the email. The answer is the same when the email is already used. Then the owner gets an email about it.")
    @ApiErrors({LeakedPasswordException.class, SwitchedOffException.class, TooManyRequestsException.class})
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void signUp(@Valid @RequestBody SignUpRequest request, HttpServletRequest http) {
        rateLimiter.check(SIGN_UPS, ClientAddress.of(http));

        switches.check(AppSwitch.SIGN_UP);
        signUps.signUp(request.email(), request.name(), request.password());
    }
}
