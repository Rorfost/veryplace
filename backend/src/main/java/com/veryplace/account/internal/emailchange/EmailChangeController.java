package com.veryplace.account.internal.emailchange;

import com.veryplace.account.internal.shared.LeakedPasswordException;
import com.veryplace.account.internal.shared.NoPasswordException;
import com.veryplace.account.internal.shared.WrongCurrentPasswordException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class EmailChangeController {

    private static final RateLimit CONFIRMATIONS = new RateLimit("email-change-confirmation", 60, Duration.ofHours(1));
    private static final RateLimit UNDOS = new RateLimit("email-change-undo", 60, Duration.ofHours(1));

    private final EmailChangeService changes;
    private final EmailUndoService undos;
    private final RateLimiter rateLimiter;

    @Operation(
            summary = "Show the new email that waits for confirmation",
            description = "Also says when the next change is possible.")
    @GetMapping("/accounts/me/email-change")
    EmailChangeResponse showMyEmailChange(@AuthenticationPrincipal UUID accountId) {
        return changes.show(accountId);
    }

    @Operation(
            summary = "Ask for a new email",
            description =
                    "Needs the current password, and sends a link to the new address. The old one stays until the user"
                            + " opens the link. The answer is the same when another account uses the new address.")
    @ApiErrors({
        WrongCurrentPasswordException.class,
        NoPasswordException.class,
        SameEmailException.class,
        EmailChangedRecentlyException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/accounts/me/email-change")
    @ResponseStatus(HttpStatus.ACCEPTED)
    EmailChangeResponse changeMyEmail(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody ChangeEmailRequest request) {
        changes.request(accountId, request.newEmail(), request.currentPassword());

        return changes.show(accountId);
    }

    @Operation(
            summary = "Cancel the change of the email",
            description = "The link stops working. The answer is the same when no change waits.")
    @DeleteMapping("/accounts/me/email-change")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancelMyEmailChange(@AuthenticationPrincipal UUID accountId) {
        changes.cancel(accountId);
    }

    @Operation(
            summary = "Confirm the new email",
            description = "Needs the code from the link, and a login to the account that asked for the change.")
    @ApiErrors({
        InvalidEmailChangeLinkException.class,
        LinkOfAnotherAccountException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/auth/confirm-email-change")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmEmailChange(
            @AuthenticationPrincipal UUID accountId,
            @Valid @RequestBody ConfirmEmailChangeRequest request,
            HttpServletRequest http) {
        rateLimiter.check(CONFIRMATIONS, ClientAddress.of(http));

        changes.confirm(accountId, request.token());
    }

    /** Does not log the user in. They do that next, with the old email and the new password. */
    @Operation(
            summary = "Undo the change of the email",
            description =
                    "Needs the code from the link that we sent to the old address. Brings the old email back, saves the"
                            + " new password and logs out all devices.")
    @ApiErrors({
        InvalidUndoLinkException.class,
        EmailUsedException.class,
        LeakedPasswordException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/auth/undo-email-change")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void undoEmailChange(@Valid @RequestBody UndoEmailChangeRequest request, HttpServletRequest http) {
        rateLimiter.check(UNDOS, ClientAddress.of(http));

        undos.undo(request.token(), request.newPassword());
    }
}
