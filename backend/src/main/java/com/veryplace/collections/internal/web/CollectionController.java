package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessService;
import com.veryplace.collections.internal.service.CollectionDetails;
import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.CollectionNameTakenException;
import com.veryplace.collections.internal.service.CollectionNotFoundException;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.collections.internal.service.TooManyCollectionsException;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/collections")
@RequiredArgsConstructor
class CollectionController {

    private final CollectionService collections;
    private final CollectionLimits limits;
    private final AccessService access;

    @Operation(
            summary = "Show my collections",
            description =
                    "All of them. The one that changed last comes first. Collections in the trash are not in the list.")
    @GetMapping
    CollectionsResponse showMyCollections(@AuthenticationPrincipal UUID accountId) {
        return CollectionsResponse.from(collections.findAll(accountId));
    }

    @Operation(
            summary = "Create a collection",
            description =
                    "Each name exists only once. A user can have up to 200 collections. A new collection is private, until"
                            + " its owner makes a link to it.")
    @ApiErrors({CollectionNameTakenException.class, TooManyCollectionsException.class, TooManyRequestsException.class})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CollectionResponse createCollection(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody CreateCollectionRequest request) {
        limits.checkChange(accountId);

        return CollectionResponse.from(collections.create(accountId, request.name(), request.description()));
    }

    @Operation(
            summary = "Show a collection with everything in it",
            description = "Mine, or one that somebody shared with me. Then private things are missing.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping("/{collectionId}")
    CollectionResponse showCollection(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        CollectionDetails details = collections.find(accountId, collectionId);

        return CollectionResponse.from(details, access.describe(accountId, details.collection()));
    }

    @Operation(
            summary = "Change the name, the description or a switch of a collection",
            description = "A field that the request does not have stays the same.")
    @ApiErrors({CollectionNotFoundException.class, CollectionNameTakenException.class, TooManyRequestsException.class})
    @PatchMapping("/{collectionId}")
    CollectionResponse updateCollection(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody UpdateCollectionRequest request) {
        limits.checkChange(accountId);

        return CollectionResponse.from(collections.update(accountId, collectionId, request.toChanges()));
    }

    @Operation(
            summary = "Delete a collection",
            description = "The collection goes to the trash. The owner can restore it for 30 days. Its things stay.")
    @ApiErrors(CollectionNotFoundException.class)
    @DeleteMapping("/{collectionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCollection(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        collections.moveToTrash(accountId, collectionId);
    }

    @Operation(
            summary = "Restore a deleted collection",
            description =
                    "Works for 30 days after the collection was deleted. It has the same things in the same order. It fails"
                            + " when the user made a new collection with the same name in the meantime.")
    @ApiErrors({CollectionNotFoundException.class, CollectionNameTakenException.class, TooManyRequestsException.class})
    @PostMapping("/{collectionId}/restore")
    CollectionResponse restoreCollection(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        limits.checkChange(accountId);

        return CollectionResponse.from(collections.restore(accountId, collectionId));
    }
}
