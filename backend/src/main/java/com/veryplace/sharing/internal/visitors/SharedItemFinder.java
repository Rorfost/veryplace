package com.veryplace.sharing.internal.visitors;

import com.veryplace.account.AccountService;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.internal.access.SharedItemNotFoundException;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Finds a shared item by its public link, and stops visitors who guess links. People type links from paper, so capital
 * letters are fine.
 */
@Component
@RequiredArgsConstructor
class SharedItemFinder {

    /** High enough for a college, where many people share one network. */
    private static final RateLimit UNKNOWN_LINKS = new RateLimit("unknown-link", 100, Duration.ofMinutes(10));

    private final SharedItemRepository items;
    private final AccountService accounts;
    private final RateLimiter rateLimiter;

    /** @param end the code, or the name that a guest chose */
    SharedItemEntity findByCode(String end, String visitorAddress) {
        return find(() -> items.findByCodeOrGuestName(inSmallLetters(end)), visitorAddress);
    }

    /** @param username the current username of the owner, or an old one */
    SharedItemEntity findByName(String username, String name, String visitorAddress) {
        return find(
                () -> accounts.findIdByUsername(inSmallLetters(username))
                        .flatMap(ownerId -> items.findByAccountIdAndName(ownerId, inSmallLetters(name))),
                visitorAddress);
    }

    private SharedItemEntity find(Supplier<Optional<SharedItemEntity>> search, String visitorAddress) {
        // Count first. After too many wrong guesses, a right one must not work either.
        rateLimiter.check(UNKNOWN_LINKS, visitorAddress);

        SharedItemEntity item = search.get().orElseThrow(SharedItemNotFoundException::new);

        // Only links that do not exist count.
        rateLimiter.giveBack(UNKNOWN_LINKS, visitorAddress);

        return item;
    }

    private static String inSmallLetters(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
