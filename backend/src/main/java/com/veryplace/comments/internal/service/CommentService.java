package com.veryplace.comments.internal.service;

import com.veryplace.access.Right;
import com.veryplace.account.AccountService;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.comments.internal.persistence.Comment;
import com.veryplace.comments.internal.persistence.CommentRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Comments about a collection, only for its owner and the people in its list. {@link OpenCollections#open} keeps everybody
 * else out, also somebody with a link.
 */
@Service
@RequiredArgsConstructor
public class CommentService {

    private static final int PAGE_SIZE = 30;

    private final CommentRepository comments;
    private final OpenCollections collections;
    private final AccountService accounts;

    /** @param before the last comment of the page before. {@code null} for the first page */
    @Transactional(readOnly = true)
    public CommentPage find(UUID accountId, UUID collectionId, UUID before) {
        OpenCollection collection = collections.open(accountId, collectionId, Right.VIEW);
        List<Comment> found = comments.findIn(collectionId, before, PAGE_SIZE + 1);
        List<Comment> page = found.stream().limit(PAGE_SIZE).toList();

        return describe(
                collection, page, found.size() > PAGE_SIZE ? page.getLast().id() : null);
    }

    /** @return a page with only the new comment */
    @Transactional
    public CommentPage write(UUID accountId, UUID collectionId, String text) {
        OpenCollection collection = collections.open(accountId, collectionId, Right.VIEW);

        return describe(collection, List.of(comments.add(collectionId, accountId, text)), null);
    }

    private CommentPage describe(OpenCollection collection, List<Comment> page, UUID nextCursor) {
        return new CommentPage(
                page,
                accounts.findPeople(
                        page.stream().map(Comment::accountId).distinct().toList()),
                collection.accountId(),
                collection.isOwner(),
                comments.countIn(collection.id()),
                nextCursor);
    }

    @Transactional
    public void delete(UUID accountId, UUID commentId) {
        Comment comment = comments.find(commentId).orElseThrow(CommentNotFoundException::new);

        if (!canDelete(accountId, comment)) {
            throw new NotMyCommentException();
        }

        comments.delete(commentId);
    }

    private boolean canDelete(UUID accountId, Comment comment) {
        try {
            OpenCollection collection = collections.open(accountId, comment.collectionId(), Right.VIEW);

            return collection.isOwner() || comment.accountId().equals(accountId);
        } catch (CollectionNotFoundException exception) {
            // The same answer as for a comment that does not exist.
            throw new CommentNotFoundException();
        }
    }
}
