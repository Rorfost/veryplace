package com.veryplace.tags.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.tags.internal.service.TagLimits;
import com.veryplace.tags.internal.service.TagNameTakenException;
import com.veryplace.tags.internal.service.TagNotFoundException;
import com.veryplace.tags.internal.service.TagService;
import com.veryplace.tags.internal.service.TooManyTagsException;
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
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
class TagController {

    private final TagService tags;
    private final TagLimits limits;

    @Operation(summary = "Show my tags", description = "All of them, from A to Z. Notes use them.")
    @GetMapping
    TagsResponse showMyTags(@AuthenticationPrincipal UUID accountId) {
        return TagsResponse.from(tags.findAll(accountId));
    }

    @Operation(
            summary = "Create a tag",
            description = "Each name exists only once. A # at the start is left out. A user can have up to 500.")
    @ApiErrors({TagNameTakenException.class, TooManyTagsException.class, TooManyRequestsException.class})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TagResponse createTag(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody TagRequest request) {
        limits.checkChange(accountId);

        return TagResponse.from(tags.create(accountId, request.name()));
    }

    @Operation(summary = "Rename a tag", description = "The new name shows at everything that has this tag.")
    @ApiErrors({TagNotFoundException.class, TagNameTakenException.class, TooManyRequestsException.class})
    @PatchMapping("/{tagId}")
    TagResponse renameTag(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID tagId, @Valid @RequestBody TagRequest request) {
        limits.checkChange(accountId);

        return TagResponse.from(tags.rename(accountId, tagId, request.name()));
    }

    @Operation(
            summary = "Delete a tag",
            description = "The notes, tasks and bookmarks with it are not deleted. They only lose this tag.")
    @ApiErrors(TagNotFoundException.class)
    @DeleteMapping("/{tagId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteTag(@AuthenticationPrincipal UUID accountId, @PathVariable UUID tagId) {
        tags.delete(accountId, tagId);
    }
}
