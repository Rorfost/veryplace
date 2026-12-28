package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import com.veryplace.bookmarks.internal.website.PageDetails;
import com.veryplace.bookmarks.internal.website.WebsiteVisitor;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Asks a website for its title in the background, so nobody waits for a slow website.
 *
 * <p>It has its own threads. With the ones for our emails, slow websites could stop the email for a new password. After
 * a crash, a bookmark just stays without a title.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class WebsiteLookup {

    /** Who comes after this many gets no title. This only happens when somebody attacks us. */
    private static final int MOST_WAITING = 1000;

    private final ThreadPoolExecutor visits = new ThreadPoolExecutor(
            WebsiteVisitor.MOST_AT_ONCE,
            WebsiteVisitor.MOST_AT_ONCE,
            0,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(MOST_WAITING),
            Thread.ofPlatform().daemon().name("website-visit-", 1).factory());

    /** The changes of a user can start visits too, and there may be many more changes than new bookmarks. */
    private static final RateLimit VISITS = new RateLimit("bookmark-visit", 300, Duration.ofHours(1));

    private final WebsiteVisitor visitor;
    private final BookmarkRepository bookmarks;
    private final TransactionTemplate transaction;
    private final RateLimiter rateLimiter;

    /** Call it in the transaction that saves the bookmark. The visit starts right after it. */
    void startAfterSaving(BookmarkEntity bookmark) {
        bookmark.startLookup();

        UUID bookmarkId = bookmark.getId();
        UUID accountId = bookmark.getAccountId();
        String url = bookmark.getUrl();

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                start(accountId, bookmarkId, url);
            }
        });
    }

    private void start(UUID accountId, UUID bookmarkId, String url) {
        try {
            visits.execute(() -> lookUp(accountId, bookmarkId, url));
        } catch (RejectedExecutionException _) {
            log.warn("Too many websites wait for a visit, so a bookmark gets no title");
        }
    }

    private void lookUp(UUID accountId, UUID bookmarkId, String url) {
        try {
            PageDetails found = rateLimiter.tryOnce(VISITS, accountId.toString())
                    ? visitor.visit(url).orElse(PageDetails.NONE)
                    : PageDetails.NONE;

            transaction.executeWithoutResult(_ -> bookmarks
                    .findAndLockByIdAndUrl(bookmarkId, url)
                    .ifPresent(bookmark -> bookmark.finishLookup(found.title(), found.description())));
        } catch (RuntimeException exception) {
            // Without its message, because it can have the address.
            log.warn(
                    "Could not save the title of a website: {}",
                    exception.getClass().getSimpleName());
        }
    }

    @PreDestroy
    void stop() {
        visits.shutdownNow();
    }
}
