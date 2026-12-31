package com.veryplace.collections.internal.web;

import com.veryplace.access.RightTooLowException;
import com.veryplace.account.AccountService;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.internal.service.CollectionHistory;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.PlaceNotFoundException;
import com.veryplace.collections.internal.service.PlaceService;
import com.veryplace.collections.internal.service.ThingNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** What several people did in one collection, and how to undo it. */
@RestController
@RequestMapping("/api/v1/collections/{collectionId}")
@RequiredArgsConstructor
class HistoryController {

    private final CollectionHistory history;
    private final PlaceService places;
    private final AccountService accounts;
    private final CollectionLimits limits;

    @Operation(
            summary = "Show what happened in my collection",
            description = "Who added, changed or took out something in the last 90 days. Only the owner can see it.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping("/history")
    HistoryResponse showHistory(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @RequestParam(required = false) UUID cursor) {

        CollectionHistory.Page page = history.findPage(accountId, collectionId, cursor);
        List<UUID> personIds = page.entries().stream()
                .map(described -> described.entry().personId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        return HistoryResponse.from(page, accountId, accounts.findPeople(personIds));
    }

    @Operation(
            summary = "Put a thing back that somebody took out of a collection",
            description =
                    "It gets the same place as before. The owner can put back everything, and an editor only what this person"
                            + " took out. After 90 days it is not possible anymore.")
    @ApiErrors({
        CollectionNotFoundException.class,
        RightTooLowException.class,
        PlaceNotFoundException.class,
        ThingNotFoundException.class,
        CollectionFullException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/things/{placeId}/put-back")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void putThingBack(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId, @PathVariable UUID placeId) {

        limits.checkChange(accountId);
        places.putBack(accountId, collectionId, placeId);
    }

    @Operation(
            summary = "Delete what one person added to my collection",
            description =
                    "The things go to the trash of the owner. It also works after the owner removed this person from the list."
                            + " What the person changed in other things stays.")
    @ApiErrors({CollectionNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping("/people/{personId}/things")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteThingsOfPerson(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId, @PathVariable UUID personId) {

        limits.checkChange(accountId);
        places.deleteAddedBy(accountId, collectionId, personId);
    }
}
