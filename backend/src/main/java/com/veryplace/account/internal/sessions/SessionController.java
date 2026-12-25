package com.veryplace.account.internal.sessions;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.LoginSessions;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
class SessionController {

    private final LoginSessions sessions;

    @Operation(
            summary = "Show the devices where the user is logged in",
            description = "This device is first, then the ones that were used last.")
    @GetMapping
    List<SessionResponse> showMySessions(@AuthenticationPrincipal UUID accountId, HttpServletRequest http) {
        return sessions.findAll(accountId, http).stream()
                .map(SessionResponse::from)
                .toList();
    }

    @Operation(summary = "Log out one device", description = "The device needs a new login for its next request.")
    @ApiErrors(SessionNotFoundException.class)
    @DeleteMapping("/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logOutDevice(@AuthenticationPrincipal UUID accountId, @PathVariable UUID sessionId) {
        if (!sessions.endOne(accountId, sessionId)) {
            throw new SessionNotFoundException();
        }
    }

    @Operation(
            summary = "Log out all other devices",
            description = "Only this device stays logged in. The answer is the same when there is no other device.")
    @DeleteMapping("/others")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logOutOtherDevices(@AuthenticationPrincipal UUID accountId, HttpServletRequest http) {
        sessions.endOthers(accountId, http);
    }
}
