package com.veryplace.comments.internal.service;

import com.veryplace.comments.internal.persistence.CommentRepository;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** What this user wrote, never what others wrote. */
@Component
@RequiredArgsConstructor
class CommentExport implements ExportPart {

    private final CommentRepository comments;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "comments",
                comments.findAllOf(accountId).stream()
                        .map(comment ->
                                new ExportedComment(comment.collectionId(), comment.text(), comment.writtenAt())));
    }

    private record ExportedComment(UUID collectionId, String text, Instant writtenAt) {}
}
