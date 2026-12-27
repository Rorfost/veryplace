package com.veryplace.admin.internal.users;

import com.veryplace.account.SecurityEventsResponse;
import com.veryplace.account.UserDirectory;
import com.veryplace.account.UserStatus;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.feedback.ReportCasePage;
import com.veryplace.feedback.ReportCases;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
class UserController {

    private static final String CURSOR = "The \"nextCursor\" of the page before. Leave it out for the first page.";

    private final UserService users;
    private final UserDirectory directory;
    private final ReportCases reportCases;

    @Operation(summary = "List the users", description = "The newest is first. Deleted users are here too.")
    @GetMapping("/users")
    UsersResponse listUsers(
            @Parameter(description = "Leave it out for all.") @RequestParam(required = false) UserStatus status,
            @Parameter(description = "The ID of the account, or a part of the email, the name or a username.")
                    @RequestParam(defaultValue = "")
                    @Size(max = 254)
                    String search,
            @Parameter(description = CURSOR) @RequestParam(required = false) UUID cursor) {

        return users.findPage(status, search, cursor);
    }

    @Operation(
            summary = "List the users who use the app most",
            description = "At most 50, by the space of their files or by the opens of their shared items.")
    @GetMapping("/top-users")
    List<UserRowResponse> listTopUsers(@RequestParam TopUsersBy by) {
        return users.findTopUsers(by);
    }

    @Operation(
            summary = "Show one user",
            description = "The account, the devices and numbers. Never the content or the name of something private.")
    @ApiErrors(UserNotFoundException.class)
    @GetMapping("/users/{userId}")
    UserDetailsResponse showUser(@PathVariable UUID userId, HttpServletRequest http) {
        return users.find(userId, http);
    }

    @Operation(
            summary = "Show what happened with the security of an account",
            description = "The same list that the user sees, from the last 90 days. The newest is first.")
    @ApiErrors(UserNotFoundException.class)
    @GetMapping("/users/{userId}/security-events")
    SecurityEventsResponse listSecurityEvents(
            @PathVariable UUID userId, @Parameter(description = CURSOR) @RequestParam(required = false) UUID cursor) {

        return directory.findSecurityEvents(userId, cursor);
    }

    @Operation(
            summary = "List what people reported of one user",
            description = "Open and resolved cases. The case with the newest report is first.")
    @GetMapping("/users/{userId}/report-cases")
    ReportCasePage listReportCasesOfUser(
            @PathVariable UUID userId, @Parameter(description = CURSOR) @RequestParam(required = false) UUID cursor) {

        return reportCases.findPageOf(userId, cursor);
    }
}
