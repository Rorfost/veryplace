package com.veryplace.community.internal.web;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.TooManyPublicCollectionsException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.community.internal.service.CannotPublishYetException;
import com.veryplace.community.internal.service.CommunityLimits;
import com.veryplace.community.internal.service.PublicationService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Only for the owner of a collection. */
@RestController
@RequestMapping("/api/v1/collections/{collectionId}/publication")
@RequiredArgsConstructor
class PublicationController {

    private final PublicationService publications;
    private final CommunityLimits limits;

    @Operation(
            summary = "Show if everybody can find my collection",
            description = "Also says what is missing, and how many people said thank you or saved a copy.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping
    PublicationResponse showPublication(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        return PublicationResponse.from(publications.find(accountId, collectionId));
    }

    @Operation(
            summary = "Publish my collection",
            description =
                    "Everybody finds it on Discover and on my public profile, also without a login. It needs a public profile,"
                            + " and a link without a password, an end, a limit or the right to edit. Up to 50 collections.")
    @ApiErrors({
        CollectionNotFoundException.class,
        CannotPublishYetException.class,
        TooManyPublicCollectionsException.class,
        TooManyRequestsException.class
    })
    @PutMapping
    PublicationResponse publishCollection(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        limits.checkChange(accountId);

        return PublicationResponse.from(publications.publish(accountId, collectionId));
    }

    @Operation(
            summary = "Take my collection away from Discover",
            description = "The link stays. Everybody who has it can still open the collection.")
    @ApiErrors({CollectionNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping
    PublicationResponse withdrawCollection(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        limits.checkChange(accountId);

        return PublicationResponse.from(publications.withdraw(accountId, collectionId));
    }
}
