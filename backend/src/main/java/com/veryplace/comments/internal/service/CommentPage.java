package com.veryplace.comments.internal.service;

import com.veryplace.account.Person;
import com.veryplace.comments.internal.persistence.Comment;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The comments in one collection, for one reader.
 *
 * @param people who wrote them. Somebody whose account does not work now is missing
 * @param isOwner the reader owns the collection, and can delete every comment
 * @param nextCursor send it back to get older ones. {@code null} on the last page
 */
public record CommentPage(
        List<Comment> comments, Map<UUID, Person> people, UUID readerId, boolean isOwner, int total, UUID nextCursor) {}
