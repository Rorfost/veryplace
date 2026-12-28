package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.dashboard.RecentBookmark;
import com.veryplace.bookmarks.dashboard.RecentBookmarks;
import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkFilter;
import com.veryplace.bookmarks.internal.persistence.BookmarkList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultRecentBookmarks implements RecentBookmarks {

    private static final BookmarkFilter ALL = new BookmarkFilter(null, null);

    private final BookmarkList list;

    @Override
    @Transactional(readOnly = true)
    public List<RecentBookmark> find(UUID accountId, int max) {
        return list.find(accountId, ALL, null, max).stream()
                .map(DefaultRecentBookmarks::toRecentBookmark)
                .toList();
    }

    private static RecentBookmark toRecentBookmark(BookmarkEntity bookmark) {
        return new RecentBookmark(
                bookmark.getId(),
                bookmark.getUrl(),
                bookmark.getTitle(),
                bookmark.isLookingUp(),
                bookmark.getCreatedAt());
    }
}
