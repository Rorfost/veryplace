package com.veryplace.collections.internal.web;

import com.veryplace.account.AccountService;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.internal.persistence.WaitingThing;
import com.veryplace.collections.internal.service.CollectingService;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.WaitingThingNotFoundException;
import com.veryplace.collections.internal.service.WaitingThings;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.InvalidEndDateException;
import com.veryplace.sharing.errors.NewAccountLimitException;
import com.veryplace.sharing.errors.SharedItemLockedException;
import com.veryplace.sharing.errors.TooManyLinksException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** For the owner of a collection that collects things from other people. */
@RestController
@RequestMapping("/api/v1/collections/{collectionId}")
@RequiredArgsConstructor
class CollectingController {

    private final CollectingService collecting;
    private final CollectionLimits limits;
    private final SharingService sharing;
    private final AccountService accounts;

    @Operation(
            summary = "Show how people can add things to my collection",
            description = "Shows the link that only collects, and its rules. Only the owner sees them.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping("/collecting")
    CollectingResponse showCollecting(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        return CollectingResponse.from(collecting.find(accountId, collectionId));
    }

    @Operation(
            summary = "Let people add things to my collection",
            description =
                    "Makes a link that only collects, or changes its rules and turns it on again. Everything that people"
                            + " send waits until I keep it, and only I see it. It uses my space.")
    @ApiErrors({
        CollectionNotFoundException.class,
        SharedItemLockedException.class,
        InvalidEndDateException.class,
        TooManyLinksException.class,
        NewAccountLimitException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/collecting")
    CollectingResponse startCollecting(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody CollectingRequest request) {
        sharing.checkChangeLimit(accountId);

        if (collecting.find(accountId, collectionId).link() == null) {
            sharing.checkLimits(accountId);
        }

        return CollectingResponse.from(
                collecting.start(accountId, collectionId, request.toRules(), request.expiresAt()));
    }

    @Operation(
            summary = "Stop collecting",
            description = "Turns the link off. What waits already stays, and I can still keep it.")
    @ApiErrors({CollectionNotFoundException.class, SharedItemLockedException.class, TooManyRequestsException.class})
    @DeleteMapping("/collecting")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopCollecting(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        sharing.checkChangeLimit(accountId);
        collecting.stop(accountId, collectionId);
    }

    @Operation(
            summary = "Show what people sent for my collection",
            description = "Only what waits. After 30 days, a waiting thing is deleted.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping("/waiting-things")
    WaitingThingsResponse showWaitingThings(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        WaitingThings waiting = collecting.findWaiting(accountId, collectionId);
        List<UUID> senders = waiting.things().stream()
                .map(WaitingThing::personId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        return WaitingThingsResponse.from(waiting, accounts.findPeople(senders));
    }

    @Operation(
            summary = "Keep waiting things",
            description = "They go to the end of the collection and belong to me. All of them or none.")
    @ApiErrors({
        CollectionNotFoundException.class,
        WaitingThingNotFoundException.class,
        CollectionFullException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/waiting-things/keep")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void keepWaitingThings(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody WaitingThingsRequest request) {
        limits.checkChange(accountId);
        collecting.keep(accountId, collectionId, request.ids());
    }

    @Operation(summary = "Delete waiting things", description = "Nobody can bring them back.")
    @ApiErrors({CollectionNotFoundException.class, WaitingThingNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/waiting-things/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteWaitingThings(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody WaitingThingsRequest request) {
        limits.checkChange(accountId);
        collecting.delete(accountId, collectionId, request.ids());
    }
}
