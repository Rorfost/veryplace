package com.veryplace.admin.internal.users;

import com.veryplace.account.SecurityEventsResponse;
import com.veryplace.account.UserDirectory;
import com.veryplace.account.UserStatus;
import com.veryplace.account.errors.UserChangedException;
import com.veryplace.account.errors.UserNotFoundException;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.admin.internal.history.AdminHistory;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.feedback.ReportCasePage;
import com.veryplace.feedback.ReportCases;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
class UserController {

    private static final String CURSOR = "The \"nextCursor\" of the page before. Leave it out for the first page.";

    private final UserService users;
    private final UserActionService actions;
    private final UserPhotos photos;
    private final UserDirectory directory;
    private final ReportCases reportCases;
    private final AdminHistory history;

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
            description =
                    "The account, the devices and numbers. Never the content or the name of something private. The"
                            + " history remembers that the admin looked at this user.")
    @ApiErrors(UserNotFoundException.class)
    @GetMapping("/users/{userId}")
    UserDetailsResponse showUser(
            @AuthenticationPrincipal UUID adminId, @PathVariable UUID userId, HttpServletRequest http) {

        UserDetailsResponse user = users.find(adminId, userId, http);
        history.recordOpened(adminId, userId);

        return user;
    }

    @Operation(
            summary = "Show the photo of a user with a public profile",
            description = "A JPEG. The photo of a private profile is private for the admin too.")
    @ApiErrors(UserPhotoNotFoundException.class)
    @GetMapping(path = "/users/{userId}/photos/{photoId}", produces = MediaType.IMAGE_JPEG_VALUE)
    byte[] showPhotoOfUser(@PathVariable UUID userId, @PathVariable UUID photoId) throws IOException {
        try (InputStream photo = photos.open(userId, photoId).orElseThrow(UserPhotoNotFoundException::new)) {
            return photo.readAllBytes();
        }
    }

    @Operation(
            summary = "Change the account of a user",
            description = "\"possibleActions\" of the user says what is possible now. Every action is saved in the"
                    + " history. The admin cannot change the own account here.")
    @ApiErrors({
        ActionIncompleteException.class,
        OwnAccountException.class,
        UserNotFoundException.class,
        UserChangedException.class,
        WrongCurrentPasswordException.class,
        TooManyRequestsException.class
    })
    @ApiResponse(responseCode = "201", description = "The user after the change")
    @ApiResponse(
            responseCode = "204",
            description = "The user is deleted for good, so there is nothing left to show",
            content = @Content)
    @PostMapping("/users/{userId}/actions")
    ResponseEntity<UserDetailsResponse> changeUser(
            @AuthenticationPrincipal UUID adminId,
            @PathVariable UUID userId,
            @Valid @RequestBody CreateUserActionRequest request,
            HttpServletRequest http) {

        actions.act(adminId, userId, request);

        if (request.action() == UserAction.DELETE_FOR_GOOD) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(users.find(adminId, userId, http));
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
