package com.veryplace.collections.internal.web;

import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.collections.internal.service.AlreadyTakenException;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.PlaceNotFoundException;
import com.veryplace.collections.internal.service.TakingNotPossibleException;
import com.veryplace.collections.internal.service.WorkService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Work for somebody who opened a collection with its link. Everybody can look, but only somebody with a login can take. */
@RestController
@RequestMapping("/api/v1/shared-collection")
@RequiredArgsConstructor
class SharedWorkController {

    private final WorkService work;
    private final OpenCollections collections;
    private final CollectionLimits limits;

    @Operation(
            summary = "Show what is taken in the collection that I opened",
            description =
                    "Needs no login, but the key that came from opening the link. Names are only for people with a"
                            + " login, and so is everything in a wish list.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @GetMapping("/work")
    WorkResponse showSharedWork(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey) {
        OpenCollection me = collections.visit(visitKey, accountId);

        return WorkResponse.from(work.find(me), me);
    }

    @Operation(summary = "Take a thing in the collection that I opened", description = "Needs a login.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemTurnedOffException.class,
        PlaceNotFoundException.class,
        TakingNotPossibleException.class,
        AlreadyTakenException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/taken-things")
    WorkResponse takeSharedThing(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey,
            @Valid @RequestBody TakeThingRequest request) {
        limits.checkChange(accountId);
        OpenCollection me = collections.visit(visitKey, accountId);

        return WorkResponse.from(work.take(me, request.placeId()), me);
    }
}
