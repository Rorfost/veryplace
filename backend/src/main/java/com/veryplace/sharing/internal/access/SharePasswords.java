package com.veryplace.sharing.internal.access;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.errors.SharePasswordNeededException;
import com.veryplace.sharing.errors.WrongSharePasswordException;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** The passwords of shared items, with limits for people who guess them. */
@Component
@RequiredArgsConstructor
class SharePasswords {

    /** Counts the visitor together with the item. So someone who mistypes one password can still open other items. */
    private static final RateLimit WRONG_TRIES_OF_ONE_VISITOR =
            new RateLimit("share-password", 10, Duration.ofMinutes(15));

    /** Stops someone who guesses from many addresses. Six digits would still take more than a year. */
    private static final RateLimit WRONG_TRIES_FOR_ONE_ITEM =
            new RateLimit("share-password-item", 100, Duration.ofHours(1));

    private final PasswordEncoder encoder;
    private final RateLimiter rateLimiter;

    String hash(String password) {
        return encoder.encode(password);
    }

    /** Refuses a wrong password. This is slow, so call it before a transaction starts. */
    void check(SharedItemEntity item, String password, String visitorAddress) {
        if (item.getPasswordHash() == null) {
            return;
        }

        if (!StringUtils.hasLength(password)) {
            throw new SharePasswordNeededException();
        }

        String everyone = item.getId().toString();
        String visitor = everyone + " " + visitorAddress;

        // Count first. Otherwise many guesses at the same moment would all get through.
        rateLimiter.check(WRONG_TRIES_OF_ONE_VISITOR, visitor);
        rateLimiter.check(WRONG_TRIES_FOR_ONE_ITEM, everyone);

        if (!encoder.matches(password, item.getPasswordHash())) {
            throw new WrongSharePasswordException();
        }

        // Only wrong passwords count, so an item with many visitors never blocks the ones who know the password.
        rateLimiter.giveBack(WRONG_TRIES_OF_ONE_VISITOR, visitor);
        rateLimiter.giveBack(WRONG_TRIES_FOR_ONE_ITEM, everyone);
    }
}
