package com.veryplace.community.internal.web;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.community.internal.service.CommunityLimits;
import com.veryplace.community.internal.service.DiscoverService;
import com.veryplace.community.internal.service.PeopleFollowService;
import com.veryplace.community.internal.service.ReactionService;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.profiles.PublicPeople;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Collections that everybody can find. Their owners published them. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class PublicCollectionController {

    /** In a header and not in the address, because many servers write every address into a log. */
    private static final String VISIT_KEY = "X-Visit-Key";

    private final DiscoverService discover;
    private final ReactionService reactions;
    private final PeopleFollowService follows;
    private final PublicPeople people;
    private final OpenCollections collections;
    private final CommunityLimits limits;

    @Operation(
            summary = "Find public collections",
            description =
                    "Needs no login. The newest is first. A collection is here only while its link works for everybody, and while"
                            + " the profile of its owner is public.")
    @ApiErrors({ProfileNotFoundException.class, TooManyRequestsException.class})
    @GetMapping("/public-collections")
    PublicCollectionsResponse showPublicCollections(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(
                            description =
                                    "Words in the name or the description. The beginning of a word is enough. A username finds"
                                            + " everything of this person.")
                    @RequestParam(required = false)
                    @Size(max = 100, message = "must have at most 100 characters")
                    String search,
            @Parameter(description = "Only the collections of the person with this username.")
                    @RequestParam(required = false)
                    String author,
            @Parameter(description = "\"POPULAR\" has only one page, and it works without the other filters.")
                    @RequestParam(defaultValue = "NEWEST")
                    DiscoverOrder order,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor,
            HttpServletRequest request) {

        String address = ClientAddress.of(request);
        limits.checkPage(address);

        if (order == DiscoverOrder.POPULAR) {
            return PublicCollectionsResponse.from(discover.findPopular(accountId));
        }

        UUID authorId = author == null ? null : people.findAccount(author, address);

        return PublicCollectionsResponse.from(
                discover.findNewest(search == null || search.isBlank() ? null : search, authorId, cursor, accountId));
    }

    @Operation(
            summary = "Show new public collections from the people who I follow",
            description = "The newest is first.")
    @GetMapping("/followed-collections")
    PublicCollectionsResponse showFollowedCollections(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return PublicCollectionsResponse.from(discover.findFollowed(accountId, cursor));
    }

    @Operation(
            summary = "Say thank you for a public collection",
            description =
                    "Everybody sees how many people said it, but nobody sees who. For my own one, it does nothing.")
    @ApiErrors({CollectionNotFoundException.class, TooManyRequestsException.class})
    @PutMapping("/public-collections/{collectionId}/thanks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void sayThankYou(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        limits.checkChange(accountId);
        reactions.thank(accountId, collectionId);
    }

    @Operation(summary = "Take my thank you back", description = "Does nothing when I never said it.")
    @ApiErrors(TooManyRequestsException.class)
    @DeleteMapping("/public-collections/{collectionId}/thanks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void takeThankYouBack(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        limits.checkChange(accountId);
        reactions.takeBack(accountId, collectionId);
    }

    @Operation(
            summary = "Show the thanks for the collection that I opened",
            description = "Needs no login, but the key that came from opening the link.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @GetMapping("/shared-collection/community")
    SharedCommunityResponse showSharedCommunity(
            @AuthenticationPrincipal UUID accountId, @RequestHeader(VISIT_KEY) String visitKey) {
        OpenCollection opened = collections.visit(visitKey, accountId);
        PublicCollectionResponse shown = discover.findOne(opened.id(), accountId)
                .map(PublicCollectionResponse::from)
                .orElse(null);

        return new SharedCommunityResponse(
                shown, shown != null && accountId != null && follows.isFollowing(accountId, opened.ownerId()));
    }
}
