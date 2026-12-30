package com.veryplace.collections.internal.web;

import com.veryplace.access.Right;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.OpenCollections;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.FollowNotPossibleException;
import com.veryplace.collections.internal.service.FollowService;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Get an email when something is new in a collection. At most one a day, and the owner never sees who follows. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class FollowController {

    private final FollowService follows;
    private final OpenCollections collections;
    private final CollectionLimits limits;

    @Operation(
            summary = "Follow the shared collection that I opened",
            description =
                    "Needs a login, and the key that came from opening the link. The emails stop when the link is off.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        FollowNotPossibleException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/shared-collection/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void followShared(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey) {

        limits.checkChange(accountId);
        follows.follow(collections.visit(visitKey, accountId));
    }

    @Operation(
            summary = "Stop following the shared collection that I opened",
            description = "I get no more emails about new things in it. The link still works.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @DeleteMapping("/shared-collection/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopFollowingShared(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey) {

        follows.stop(accountId, collections.visit(visitKey, accountId).id());
    }

    @Operation(
            summary = "Follow a collection that somebody shared with me",
            description = "For somebody in the list of people. For the owner, it does nothing.")
    @ApiErrors({CollectionNotFoundException.class, TooManyRequestsException.class})
    @PutMapping("/collections/{collectionId}/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void follow(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        limits.checkChange(accountId);
        follows.follow(collections.open(accountId, collectionId, Right.VIEW));
    }

    @Operation(
            summary = "Stop following a collection that somebody shared with me",
            description = "I get no more emails about new things in it. It is still shared with me.")
    @ApiErrors({CollectionNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping("/collections/{collectionId}/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopFollowing(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        limits.checkChange(accountId);
        follows.stop(
                accountId, collections.open(accountId, collectionId, Right.VIEW).id());
    }

    @Operation(
            summary = "Stop following with the link in an email",
            description = "Needs no login. Answers the same for a key that does not exist.")
    @PostMapping("/stopped-follows")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopWithKey(@Valid @RequestBody StopFollowingRequest request) {
        follows.stopWithKey(request.key());
    }
}
