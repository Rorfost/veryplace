package com.veryplace.account.internal.deletion;

import com.veryplace.account.ConfirmOwnerRequest;
import com.veryplace.account.errors.NoPasswordException;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.account.errors.WrongUsernameException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.LoginSessions;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts/me/deletion")
@RequiredArgsConstructor
class AccountDeletionController {

    private final AccountDeletionService deletions;
    private final LoginSessions sessions;

    @Operation(
            summary = "Delete the account",
            description =
                    "Needs the current password, or the username when the account has no password. Logs out all devices and sends an email with a link to restore the account.")
    @ApiErrors({
        WrongCurrentPasswordException.class,
        WrongUsernameException.class,
        NoPasswordException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    DeleteAccountResponse deleteMyAccount(
            @AuthenticationPrincipal UUID accountId,
            @Valid @RequestBody ConfirmOwnerRequest request,
            HttpServletRequest http,
            HttpServletResponse response) {
        Instant restorableUntil = deletions.delete(accountId, request);
        sessions.end(http, response);

        return new DeleteAccountResponse(restorableUntil);
    }
}
