package com.veryplace.admin.internal.access;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.LoginSessions;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.time.Instant;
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

/** Opens and locks the admin area in this browser. Only the admin reaches these methods, like everything below it. */
@RestController
@RequestMapping("/api/v1/admin/access")
@RequiredArgsConstructor
class AdminAccessController {

    private final AdminLogin login;
    private final LoginSessions sessions;

    @Operation(
            summary = "Show if the admin area is open",
            description = "This does not count as a use, so the area can still lock by itself.")
    @GetMapping
    AdminAccessResponse showAccess(@Parameter(hidden = true) HttpSession session) {
        return AdminAccessResponse.of(session);
    }

    @Operation(
            summary = "Open the admin area",
            description =
                    "Needs the password and a code from the authenticator app. The area is open only in this browser. It locks after 30 minutes without use, and after 8 hours at the latest.")
    @ApiErrors({WrongAdminLoginException.class, TooManyRequestsException.class})
    @PostMapping
    AdminAccessResponse openArea(
            @AuthenticationPrincipal UUID accountId,
            @Valid @RequestBody OpenAdminAreaRequest request,
            HttpServletRequest http,
            HttpServletResponse response) {

        login.check(accountId, request.password(), request.code());

        // The old login stops here. If somebody has stolen it, they do not get into the area together with the admin.
        sessions.renew(accountId, http, response);
        AdminLock.open(http.getSession(), Instant.now());

        return AdminAccessResponse.of(http.getSession());
    }

    @Operation(summary = "Lock the admin area", description = "The normal login of the admin stays.")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void lockArea(@Parameter(hidden = true) HttpSession session) {
        AdminLock.close(session);
    }
}
