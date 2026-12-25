package com.veryplace.account.internal.passwordchange;

import com.veryplace.account.internal.shared.LeakedPasswordException;
import com.veryplace.account.internal.shared.NoPasswordException;
import com.veryplace.account.internal.shared.WrongCurrentPasswordException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.LoginSessions;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts/me/password")
@RequiredArgsConstructor
class PasswordChangeController {

    private final PasswordChangeService passwords;
    private final LoginSessions sessions;

    @Operation(
            summary = "Change the password",
            description = "Needs the current password. Logs out all other devices and gives this one a new session.")
    @ApiErrors({
        WrongCurrentPasswordException.class,
        SamePasswordException.class,
        LeakedPasswordException.class,
        NoPasswordException.class,
        TooManyRequestsException.class
    })
    @PatchMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeMyPassword(
            @AuthenticationPrincipal UUID accountId,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest http,
            HttpServletResponse response) {

        passwords.change(accountId, request.currentPassword(), request.newPassword());
        sessions.renew(accountId, http, response);
    }
}
