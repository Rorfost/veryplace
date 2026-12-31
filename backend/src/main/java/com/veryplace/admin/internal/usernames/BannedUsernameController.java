package com.veryplace.admin.internal.usernames;

import com.veryplace.account.BannedUsernames;
import com.veryplace.account.BannedUsernames.BannedUsername;
import com.veryplace.account.errors.UsernameInUseException;
import com.veryplace.common.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/banned-usernames")
@RequiredArgsConstructor
class BannedUsernameController {

    private static final String USERNAME = "[a-z][a-z0-9_]{2,29}";

    private final BannedUsernames usernames;
    private final BannedUsernameService service;

    @Operation(
            summary = "List the usernames that nobody can choose",
            description = "At most 500, the newest is first. Our own names, such as \"admin\", are not in the list.")
    @GetMapping
    List<BannedUsername> listBannedUsernames() {
        return usernames.findAll();
    }

    @Operation(
            summary = "Ban a username",
            description =
                    "For a name that belongs to nobody. To take away the name of a user, use the action REMOVE_USERNAME.")
    @ApiErrors(UsernameInUseException.class)
    @PutMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void banUsername(@AuthenticationPrincipal UUID adminId, @PathVariable @Pattern(regexp = USERNAME) String username) {

        service.ban(adminId, username);
    }

    @Operation(
            summary = "Allow a username again",
            description = "Everybody can choose it again. The change is in the history.")
    @DeleteMapping("/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void allowUsername(
            @AuthenticationPrincipal UUID adminId, @PathVariable @Pattern(regexp = USERNAME) String username) {

        service.allow(adminId, username);
    }
}
