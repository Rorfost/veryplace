package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.BookmarkStatistics;
import com.veryplace.bookmarks.UserBookmarkNumbers;
import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultBookmarkStatistics implements BookmarkStatistics {

    private final BookmarkRepository bookmarks;

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return bookmarks.count();
    }

    @Override
    @Transactional(readOnly = true)
    public UserBookmarkNumbers countOf(UUID accountId) {
        return new UserBookmarkNumbers(bookmarks.countByAccountId(accountId), bookmarks.countInTheTrashOf(accountId));
    }

    @Override
    @Transactional(readOnly = true)
    public long countNew(Instant from, Instant to) {
        return bookmarks.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
    }
}
