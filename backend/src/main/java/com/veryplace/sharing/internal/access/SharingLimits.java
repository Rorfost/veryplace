package com.veryplace.sharing.internal.access;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.errors.NewAccountLimitException;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** How much one user can share. Links, texts, secrets and files count together, so nobody gets each limit four times. */
@Component
@RequiredArgsConstructor
public class SharingLimits {

    private static final RateLimit PER_HOUR = new RateLimit("share-hour", 100, Duration.ofHours(1));
    private static final RateLimit PER_DAY = new RateLimit("share-day", 500, Duration.ofDays(1));

    /** Enough to change many items by hand. Every change can need a slow check, such as a new password. */
    private static final RateLimit CHANGES_PER_HOUR = new RateLimit("share-change", 300, Duration.ofHours(1));

    /** Low, because spam comes first from guests. High enough for a college, where many people share one network. */
    private static final RateLimit GUESTS_PER_HOUR = new RateLimit("guest-share-hour", 20, Duration.ofHours(1));

    private static final RateLimit GUESTS_PER_DAY = new RateLimit("guest-share-day", 50, Duration.ofDays(1));

    /** People who send spam often use a new account for it. */
    private static final Duration NEW_ACCOUNT_TIME = Duration.ofHours(24);

    private static final int NEW_ACCOUNT_ITEMS = 20;

    private final RateLimiter rateLimiter;
    private final AccountService accounts;
    private final SharedItemRepository items;

    /** Counts every try, also one that fails. Call it before a transaction starts. */
    void checkTries(UUID accountId) {
        rateLimiter.check(PER_HOUR, accountId.toString());
        rateLimiter.check(PER_DAY, accountId.toString());
    }

    /** Counts every try of everyone in this network who has no account. Call it before a transaction starts. */
    void checkGuest(String network) {
        if (!rateLimiter.tryOnce(GUESTS_PER_HOUR, network) || !rateLimiter.tryOnce(GUESTS_PER_DAY, network)) {
            throw new GuestLimitException();
        }
    }

    void checkChanges(UUID accountId) {
        rateLimiter.check(CHANGES_PER_HOUR, accountId.toString());
    }

    /** Counts only what the user really shared. Call it in the transaction that saves the new item. */
    void checkNewAccount(UUID accountId) {
        if (accounts.findById(accountId).filter(SharingLimits::isNew).isEmpty()) {
            return;
        }

        // Many requests at the same moment must wait for each other. Otherwise all of them would see the same number.
        items.lockNewItemsOf(accountId);

        if (items.countByAccountId(accountId) >= NEW_ACCOUNT_ITEMS) {
            throw new NewAccountLimitException();
        }
    }

    /** In something that shows many websites at once, such as a collection. */
    public int findMaxWebsites(UUID accountId) {
        return accounts.findById(accountId).filter(SharingLimits::isNew).isPresent()
                ? NEW_ACCOUNT_ITEMS
                : Integer.MAX_VALUE;
    }

    private static boolean isNew(Account account) {
        return account.createdAt().isAfter(Instant.now().minus(NEW_ACCOUNT_TIME));
    }
}
