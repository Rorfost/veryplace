package com.veryplace.collections.internal.web;

import com.veryplace.access.RightTooLowException;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.PlaceNotFoundException;
import com.veryplace.collections.internal.service.PlaceService;
import com.veryplace.collections.internal.service.SectionNotFoundException;
import com.veryplace.collections.internal.service.ThingAdder;
import com.veryplace.collections.internal.service.ThingNotFoundException;
import com.veryplace.collections.internal.service.ThingWithoutCopyException;
import com.veryplace.collections.internal.service.TooManyPlacesException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** What is in a collection. Every change answers with nothing, because the website then loads the collection again. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class PlaceController {

    private final PlaceService places;
    private final ThingAdder adder;
    private final CollectionLimits limits;

    @Operation(
            summary = "Put things into a collection",
            description =
                    "Up to 100 at once. They come to the end of the things without a section, and what is there already stays"
                            + " at its place. In a shared collection, visitors see them at once. A collection can have up to"
                            + " 500 things, and one thing can be in up to 20 collections. If one of them cannot go in,"
                            + " none does. In a collection of somebody else, a copy of each thing goes in and belongs to"
                            + " the owner, and the original stays private.")
    @ApiErrors({
        CollectionNotFoundException.class,
        RightTooLowException.class,
        ThingWithoutCopyException.class,
        ThingNotFoundException.class,
        CollectionFullException.class,
        TooManyPlacesException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/collections/{collectionId}/things")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addThings(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody AddThingsRequest request) {
        limits.checkChange(accountId);

        adder.add(accountId, collectionId, request.toReferences());
    }

    @Operation(
            summary = "Move a thing in a collection, or keep it private",
            description = "A field that the request does not have stays the same.")
    @ApiErrors({
        CollectionNotFoundException.class,
        PlaceNotFoundException.class,
        SectionNotFoundException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/collections/{collectionId}/things/{placeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updatePlace(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @PathVariable UUID placeId,
            @Valid @RequestBody UpdatePlaceRequest request) {
        limits.checkChange(accountId);

        places.change(accountId, collectionId, placeId, request.toChanges());
    }

    @Operation(summary = "Take a thing out of a collection", description = "The thing itself is not deleted.")
    @ApiErrors({CollectionNotFoundException.class, PlaceNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping("/collections/{collectionId}/things/{placeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeThing(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId, @PathVariable UUID placeId) {
        limits.checkChange(accountId);
        places.remove(accountId, collectionId, placeId);
    }

    @Operation(
            summary = "Show in which of my collections a thing is",
            description = "Also answers when the thing is in no collection.")
    @GetMapping("/collection-places")
    PlacesResponse showPlacesOfThing(
            @AuthenticationPrincipal UUID accountId, @RequestParam ThingKind kind, @RequestParam UUID thingId) {
        return PlacesResponse.from(places.findPlacesOf(accountId, kind, thingId));
    }
}
