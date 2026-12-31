package com.veryplace.sharing.internal.secrets;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.InvalidEndDateException;
import com.veryplace.sharing.errors.NewAccountLimitException;
import com.veryplace.sharing.errors.SharedItemLockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/secrets")
@RequiredArgsConstructor
class SecretController {

    private final SecretService secrets;
    private final SharingService sharing;

    @Operation(
            summary = "Share a secret that opens only one time",
            description =
                    "The browser locks the secret before it sends it, so our server can never read it. The complete link"
                            + " is the \"url\" of the answer, then \"#\" and the key. Only the browser knows it, so nobody can"
                            + " show it again later. The secret is deleted when somebody opens it, or after its end date: 7"
                            + " days without a choice, and at most 30 days.")
    @ApiErrors({
        InvalidEndDateException.class,
        InvalidSecretEndDateException.class,
        NewAccountLimitException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SecretResponse shareSecret(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody CreateSecretRequest request) {
        sharing.checkLimits(accountId);

        return secrets.create(accountId, request);
    }

    @Operation(
            summary = "Show my secrets",
            description = "The newest is first. The list says when each one was opened, and never has the content.")
    @GetMapping
    SecretsResponse showMySecrets(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return secrets.findPage(accountId, cursor);
    }

    @Operation(
            summary = "Show one of my secrets, without the content",
            description = "Nobody can read the content here, not even the owner. It opens only with the link.")
    @ApiErrors(SharedItemNotFoundException.class)
    @GetMapping("/{secretId}")
    SecretResponse showSecret(@AuthenticationPrincipal UUID accountId, @PathVariable UUID secretId) {
        return secrets.find(accountId, secretId);
    }

    @Operation(
            summary = "Delete a secret",
            description =
                    "Then nobody can open it anymore, and it is not in the list. Nobody can undo this. A secret that"
                            + " VeryPlace blocked cannot be deleted.")
    @ApiErrors({SharedItemNotFoundException.class, SharedItemLockedException.class})
    @DeleteMapping("/{secretId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSecret(@AuthenticationPrincipal UUID accountId, @PathVariable UUID secretId) {
        secrets.delete(accountId, secretId);
    }
}
