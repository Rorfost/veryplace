package com.veryplace.account.internal.securityhistory;

import com.veryplace.account.SecurityEventsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts/me/security-events")
@RequiredArgsConstructor
class SecurityHistoryController {

    private final SecurityHistoryService history;

    @Operation(
            summary = "Show what happened with the security of the account",
            description = "Logins and changes such as a new password, from the last 90 days. The newest is first.")
    @GetMapping
    SecurityEventsResponse showMySecurityEvents(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return history.findPage(accountId, cursor);
    }
}
