package com.veryplace.comments.internal.web;

import com.veryplace.comments.internal.service.CommentPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * @param comments the newest is first
 * @param total how many the collection has
 * @param nextCursor send it back to get older ones. Empty on the last page
 */
record CommentsResponse(
        List<CommentResponse> comments,
        int total,
        @Schema(nullable = true) UUID nextCursor) {

    static CommentsResponse from(CommentPage page) {
        return new CommentsResponse(
                page.comments().stream()
                        .map(comment -> CommentResponse.from(comment, page))
                        .toList(),
                page.total(),
                page.nextCursor());
    }
}
