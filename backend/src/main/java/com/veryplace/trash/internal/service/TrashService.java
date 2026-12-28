package com.veryplace.trash.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.trash.Trash;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashPosition;
import com.veryplace.trash.TrashedItem;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Puts the trash of all modules together. */
@Service
@RequiredArgsConstructor
public class TrashService {

    private static final int PAGE_SIZE = 20;

    /** One more than a page has, so we know if there is a next page. */
    private static final int ONE_MORE = PAGE_SIZE + 1;

    /** Nobody reaches this number by hand. */
    private static final RateLimit DELETIONS = new RateLimit("trash-delete", 1800, Duration.ofHours(1));

    /** Compares the IDs as text, because PostgreSQL sorts them like this and Java does not. */
    private static final Comparator<TrashedItem> LAST_DELETED_FIRST = Comparator.comparing(TrashedItem::deletedAt)
            .thenComparing(item -> item.id().toString())
            .reversed();

    private final List<Trash> trashes;
    private final RateLimiter rateLimiter;

    /** @param after the last item of the page before. {@code null} for the first page */
    @Transactional(readOnly = true)
    public TrashPage findPage(UUID accountId, TrashPosition after) {
        List<TrashedItem> found = trashes.stream()
                .flatMap(trash -> trash.find(accountId, after, ONE_MORE).stream())
                .sorted(LAST_DELETED_FIRST)
                .limit(ONE_MORE)
                .toList();

        List<TrashedItem> page = found.stream().limit(PAGE_SIZE).toList();

        return new TrashPage(page, found.size() == ONE_MORE ? positionOf(page.getLast()) : null);
    }

    @Transactional
    public void deleteForever(UUID accountId, TrashKind kind, UUID itemId) {
        rateLimiter.check(DELETIONS, accountId.toString());

        boolean isDeleted = trashes.stream()
                .filter(trash -> trash.kind() == kind)
                .anyMatch(trash -> trash.deleteForever(accountId, itemId));

        if (!isDeleted) {
            throw new TrashedItemNotFoundException();
        }
    }

    @Transactional
    public void empty(UUID accountId) {
        rateLimiter.check(DELETIONS, accountId.toString());

        trashes.forEach(trash -> trash.empty(accountId));
    }

    private static TrashPosition positionOf(TrashedItem item) {
        return new TrashPosition(item.deletedAt(), item.id());
    }
}
