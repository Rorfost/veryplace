package com.veryplace.access.internal.web;

import com.veryplace.access.internal.service.AccessLimits;
import com.veryplace.access.internal.service.SharedWithMeNotFoundException;
import com.veryplace.access.internal.service.SharedWithMeService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shared-with-me")
@RequiredArgsConstructor
class SharedWithMeController {

    private final SharedWithMeService shared;
    private final AccessLimits limits;

    @Operation(
            summary = "Show what other people share with me",
            description =
                    "The newest is first. A page has up to 30 things, and can have less when the owner deleted some.")
    @GetMapping
    SharedWithMeResponse showSharedWithMe(
            @AuthenticationPrincipal UUID accountId, @RequestParam(required = false) UUID cursor) {
        return SharedWithMeResponse.from(shared.find(accountId, cursor));
    }

    @Operation(
            summary = "Count what is new in the things that other people share with me",
            description = "For the small number in the menu. It counts at most one page of things.")
    @GetMapping("/new")
    NewSharedThingsResponse countNewSharedThings(@AuthenticationPrincipal UUID accountId) {
        return new NewSharedThingsResponse(shared.countNew(accountId));
    }

    @Operation(
            summary = "Remove a thing from my list",
            description = "I cannot open it anymore, and the owner keeps it. The owner can add me again.")
    @ApiErrors({SharedWithMeNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping("/{sharedId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeFromMyList(@AuthenticationPrincipal UUID accountId, @PathVariable UUID sharedId) {
        limits.checkChange(accountId);
        shared.remove(accountId, sharedId);
    }

    @Operation(
            summary = "Bring back a thing that I removed from my list",
            description = "Does nothing when the owner ended my access.")
    @ApiErrors({SharedWithMeNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/{sharedId}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void bringBackToMyList(@AuthenticationPrincipal UUID accountId, @PathVariable UUID sharedId) {
        limits.checkChange(accountId);
        shared.bringBack(accountId, sharedId);
    }

    @Operation(
            summary = "Block the person who shares this with me",
            description =
                    "Everything from this person leaves my list, and nothing new comes. The person does not see it. What I"
                            + " share with this person stays as it is.")
    @ApiErrors({SharedWithMeNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/{sharedId}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void blockOwner(@AuthenticationPrincipal UUID accountId, @PathVariable UUID sharedId) {
        limits.checkChange(accountId);
        shared.blockOwner(accountId, sharedId);
    }
}
