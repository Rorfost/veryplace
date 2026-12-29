package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.CollectionNotFoundException;
import com.veryplace.collections.internal.service.StepService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The own progress in a collection with steps. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class StepController {

    private final StepService steps;
    private final CollectionLimits limits;

    @Operation(
            summary = "Tick off things in my collection",
            description = "The ticks are only for me. They are not the same as a task that is done.")
    @ApiErrors({CollectionNotFoundException.class, TooManyRequestsException.class})
    @PutMapping("/collections/{collectionId}/ticks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void tickMySteps(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody TickRequest request) {
        limits.checkChange(accountId);

        steps.tickMine(accountId, collectionId, request.placeIds(), request.isTicked());
    }

    @Operation(
            summary = "Tick off things in a collection that somebody shared with me",
            description = "Needs a login, so the progress is the same on all devices. Its owner never sees it.")
    @ApiErrors({VisitEndedException.class, SharedItemTurnedOffException.class, TooManyRequestsException.class})
    @PutMapping("/shared-collection/ticks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void tickSharedSteps(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey,
            @Valid @RequestBody TickRequest request) {
        limits.checkChange(accountId);

        steps.tickAsVisitor(accountId, visitKey, request.placeIds(), request.isTicked());
    }
}
