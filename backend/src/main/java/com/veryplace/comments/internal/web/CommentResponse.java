package com.veryplace.comments.internal.web;

import com.veryplace.account.Person;
import com.veryplace.comments.internal.persistence.Comment;
import com.veryplace.comments.internal.service.CommentPage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * @param isMine I wrote it
 * @param person who wrote it. Empty for my own comment, and when the account does not work now
 * @param canDelete for the person who wrote it and for the owner of the collection
 */
record CommentResponse(
        UUID id,
        String text,
        Instant writtenAt,
        boolean isMine,
        @Schema(nullable = true) Person person,
        boolean canDelete) {

    static CommentResponse from(Comment comment, CommentPage page) {
        boolean isMine = comment.accountId().equals(page.readerId());

        return new CommentResponse(
                comment.id(),
                comment.text(),
                comment.writtenAt(),
                isMine,
                isMine ? null : page.people().get(comment.accountId()),
                isMine || page.isOwner());
    }
}
