package com.veryplace.collections.internal.web;

import com.veryplace.access.Right;
import com.veryplace.access.RightTooLowException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.collections.internal.service.AlreadyTakenException;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.PlaceNotFoundException;
import com.veryplace.collections.internal.service.TakingNotPossibleException;
import com.veryplace.collections.internal.service.WorkIsSecretException;
import com.veryplace.collections.internal.service.WorkNotFoundException;
import com.veryplace.collections.internal.service.WorkService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Who does what in my collections, and in the ones that somebody shared with me. */
@RestController
@RequestMapping("/api/v1/collections/{collectionId}")
@RequiredArgsConstructor
class WorkController {

    private final WorkService work;
    private final OpenCollections collections;
    private final CollectionLimits limits;

    @Operation(
            summary = "Show who does what in a collection",
            description = "Things that only the owner sees are missing. In a wish list, the owner learns nothing.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping("/work")
    WorkResponse showWork(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        OpenCollection me = collections.open(accountId, collectionId, Right.VIEW);

        return WorkResponse.from(work.find(me), me);
    }

    @Operation(
            summary = "Decide if people can take things",
            description = "Only for the owner. After a secret list, everything that people took is free again, because"
                    + " they took it as a secret.")
    @ApiErrors({CollectionNotFoundException.class, RightTooLowException.class, TooManyRequestsException.class})
    @PutMapping("/work-rules")
    WorkResponse changeWorkRules(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody WorkRulesRequest request) {
        limits.checkChange(accountId);
        OpenCollection me = collections.open(accountId, collectionId, Right.OWNER);

        return WorkResponse.from(work.changeRules(me, request.toRules()), me);
    }

    @Operation(
            summary = "Decide how many people can take a thing, and until when",
            description = "1 to 50 people. A task has its own date, so the day here is only for other things.")
    @ApiErrors({
        CollectionNotFoundException.class,
        PlaceNotFoundException.class,
        RightTooLowException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/things/{placeId}/work-place")
    WorkResponse changeWorkPlace(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @PathVariable UUID placeId,
            @Valid @RequestBody WorkPlaceRequest request) {
        limits.checkChange(accountId);
        OpenCollection me = collections.open(accountId, collectionId, Right.EDIT);

        return WorkResponse.from(work.changePlace(me, request.toPlace(placeId)), me);
    }

    @Operation(
            summary = "Take a thing",
            description = "When two people take the last place at the same moment, only one gets it.")
    @ApiErrors({
        CollectionNotFoundException.class,
        PlaceNotFoundException.class,
        TakingNotPossibleException.class,
        AlreadyTakenException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/things/{placeId}/take")
    WorkResponse takeThing(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId, @PathVariable UUID placeId) {
        limits.checkChange(accountId);
        OpenCollection me = collections.open(accountId, collectionId, Right.VIEW);

        return WorkResponse.from(work.take(me, placeId), me);
    }

    @Operation(
            summary = "Give things to somebody",
            description = "For the owner and the people who can edit. All of the things or none.")
    @ApiErrors({
        CollectionNotFoundException.class,
        PlaceNotFoundException.class,
        RightTooLowException.class,
        TakingNotPossibleException.class,
        WorkIsSecretException.class,
        AlreadyTakenException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/given-work")
    WorkResponse giveWork(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody GiveWorkRequest request) {
        limits.checkChange(accountId);
        OpenCollection me = collections.open(accountId, collectionId, Right.EDIT);

        return WorkResponse.from(work.give(me, request.placeIds(), request.personId(), request.note()), me);
    }

    @Operation(
            summary = "Tick or check the work of somebody",
            description = "For the owner and the people who can edit.")
    @ApiErrors({
        CollectionNotFoundException.class,
        RightTooLowException.class,
        WorkNotFoundException.class,
        WorkIsSecretException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/work/{workId}")
    WorkResponse changeWork(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @PathVariable UUID workId,
            @Valid @RequestBody ChangeWorkRequest request) {
        limits.checkChange(accountId);
        OpenCollection me = collections.open(accountId, collectionId, Right.EDIT);

        return WorkResponse.from(work.change(me, workId, request.isDone(), request.answer()), me);
    }

    @Operation(summary = "Take work away from somebody", description = "Then the thing is free again.")
    @ApiErrors({
        CollectionNotFoundException.class,
        RightTooLowException.class,
        WorkNotFoundException.class,
        WorkIsSecretException.class
    })
    @DeleteMapping("/work/{workId}")
    WorkResponse takeWorkAway(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId, @PathVariable UUID workId) {
        OpenCollection me = collections.open(accountId, collectionId, Right.EDIT);

        return WorkResponse.from(work.takeAway(me, workId), me);
    }
}
