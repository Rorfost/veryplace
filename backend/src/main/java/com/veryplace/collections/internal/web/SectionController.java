package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.CollectionNotFoundException;
import com.veryplace.collections.internal.service.SectionNotFoundException;
import com.veryplace.collections.internal.service.SectionService;
import com.veryplace.collections.internal.service.TooManySectionsException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The headings in a collection. */
@RestController
@RequestMapping("/api/v1/collections/{collectionId}/sections")
@RequiredArgsConstructor
class SectionController {

    private final SectionService sections;
    private final CollectionLimits limits;

    @Operation(
            summary = "Add a section to a collection",
            description = "At the end, and without things. A collection can have up to 50 sections.")
    @ApiErrors({CollectionNotFoundException.class, TooManySectionsException.class, TooManyRequestsException.class})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SectionResponse createSection(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody CreateSectionRequest request) {
        limits.checkChange(accountId);

        return SectionResponse.from(sections.create(accountId, collectionId, request.title()));
    }

    @Operation(
            summary = "Rename or move a section",
            description = "A field that the request does not have stays the same. The things move with their section.")
    @ApiErrors({CollectionNotFoundException.class, SectionNotFoundException.class, TooManyRequestsException.class})
    @PatchMapping("/{sectionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateSection(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @PathVariable UUID sectionId,
            @Valid @RequestBody UpdateSectionRequest request) {
        limits.checkChange(accountId);

        if (request.title() != null) {
            sections.rename(accountId, collectionId, sectionId, request.title());
        }

        if (request.afterSectionId() != null) {
            sections.move(
                    accountId, collectionId, sectionId, request.afterSectionId().orElse(null));
        }
    }

    @Operation(
            summary = "Delete a section",
            description =
                    "Only the heading goes. Its things come to the end of the section before it. Without one, they come above"
                            + " the first heading.")
    @ApiErrors({CollectionNotFoundException.class, SectionNotFoundException.class})
    @DeleteMapping("/{sectionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSection(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId, @PathVariable UUID sectionId) {
        sections.delete(accountId, collectionId, sectionId);
    }
}
