package com.veryplace.collections.internal.web;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.CollectionNameTakenException;
import com.veryplace.collections.internal.service.CopiesOffException;
import com.veryplace.collections.internal.service.NoSpaceForCopyException;
import com.veryplace.collections.internal.service.SaveCopyService;
import com.veryplace.collections.internal.service.ThingNotFoundException;
import com.veryplace.collections.internal.service.TooManyCollectionsException;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** "Save to my VeryPlace": an own, private copy of something that somebody else shares. */
@RestController
@RequestMapping("/api/v1/saved-copies")
@RequiredArgsConstructor
class SaveCopyController {

    private static final String DESCRIPTION =
            " The copy is private and has no connection to the original. It has only what I can see: no tags, no dates and no"
                    + " people. A task is open again, a short link becomes a bookmark, and a shared text becomes a note."
                    + " leftOut says which things of a collection have no copy, such as files that need too much space. At"
                    + " most 20 in one hour.";

    private final SaveCopyService copies;
    private final CollectionLimits limits;

    @Operation(
            summary = "Save a copy of something that somebody shares with me",
            description = "For a collection, a note or a file, and for a thing in a shared collection." + DESCRIPTION)
    @ApiErrors({
        ThingNotFoundException.class,
        CollectionNotFoundException.class,
        CopiesOffException.class,
        NoSpaceForCopyException.class,
        TooManyCollectionsException.class,
        CollectionNameTakenException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SavedCopyResponse saveShared(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody SaveCopyRequest request) {
        limits.checkSave(accountId);

        return SavedCopyResponse.from(copies.saveShared(accountId, request.kind(), request.id()));
    }

    @Operation(
            summary = "Save a copy of the link that I opened",
            description = "Needs a login, and the key that came from opening the link: saveKey, or visitKey for a"
                    + " collection. With \"inside\", only this thing of the collection." + DESCRIPTION)
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        ThingNotFoundException.class,
        CollectionNotFoundException.class,
        CopiesOffException.class,
        NoSpaceForCopyException.class,
        TooManyCollectionsException.class,
        CollectionNameTakenException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/from-link")
    @ResponseStatus(HttpStatus.CREATED)
    SavedCopyResponse saveFromLink(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey,
            @Valid @RequestBody SaveFromLinkRequest request) {
        limits.checkSave(accountId);

        return SavedCopyResponse.from(copies.saveWithVisit(accountId, visitKey, request.toReference()));
    }
}
