package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import java.util.List;
import java.util.UUID;

/**
 * One page of the bookmarks of a user.
 *
 * @param nextCursor asks for the next page. Empty on the last page
 */
public record BookmarkPage(List<BookmarkEntity> bookmarks, UUID nextCursor) {}
