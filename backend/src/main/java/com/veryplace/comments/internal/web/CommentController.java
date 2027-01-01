package com.veryplace.comments.internal.web;

import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.comments.internal.service.CommentLimits;
import com.veryplace.comments.internal.service.CommentNotFoundException;
import com.veryplace.comments.internal.service.CommentService;
import com.veryplace.comments.internal.service.NotMyCommentException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Comments about a collection, for its owner and the people who are invited. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class CommentController {

    private final CommentService comments;
    private final CommentLimits limits;

    @Operation(
            summary = "Show the comments about a collection",
            description =
                    "The newest is first. Only for the owner and the people in the list, never for visitors with a link.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping("/collections/{collectionId}/comments")
    CommentsResponse showComments(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return CommentsResponse.from(comments.find(accountId, collectionId, cursor));
    }

    @Operation(
            summary = "Write a comment about a collection",
            description = "Everybody in the list can do it, also with the right to only look.")
    @ApiErrors({CollectionNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/collections/{collectionId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    CommentResponse writeComment(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody NewCommentRequest request) {
        limits.checkNew(accountId);

        return CommentsResponse.from(comments.write(accountId, collectionId, request.text()))
                .comments()
                .getFirst();
    }

    @Operation(
            summary = "Delete a comment",
            description = "For the person who wrote it and for the owner of the collection. Nobody can bring it back.")
    @ApiErrors({CommentNotFoundException.class, NotMyCommentException.class})
    @DeleteMapping("/collection-comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteComment(@AuthenticationPrincipal UUID accountId, @PathVariable UUID commentId) {
        comments.delete(accountId, commentId);
    }
}
