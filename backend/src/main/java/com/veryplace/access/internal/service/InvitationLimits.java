package com.veryplace.access.internal.service;

import com.veryplace.account.Account;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * How many emails people can send through us. Our email service sends only some hundred each day, and links to a new
 * password and reminders need them too.
 *
 * <p>Do not call it inside a transaction.
 */
@Component
@RequiredArgsConstructor
public class InvitationLimits {

    private static final Duration ONE_DAY = Duration.ofDays(1);
    private static final Duration NEW_ACCOUNT = Duration.ofDays(7);

    private static final RateLimit EACH_USER = new RateLimit("invitation", 20, ONE_DAY);
    private static final RateLimit NEW_USER = new RateLimit("invitation-new-user", 5, ONE_DAY);
    private static final RateLimit ALL = new RateLimit("invitation-all", 100, ONE_DAY);
    /** Protects the inbox of a person when many accounts write to it. */
    private static final RateLimit EACH_INBOX = new RateLimit("invitation-inbox", 3, ONE_DAY);
    /** So nobody gets a second email from the same person, also not for another thing. */
    private static final RateLimit SAME_PERSON = new RateLimit("invitation-same", 1, Duration.ofDays(30));

    private final RateLimiter rateLimiter;

    /** For an invitation by email. Without the email, nobody would know about it, so the owner gets an error. */
    public void check(Account owner) {
        rateLimiter.check(isNew(owner) ? NEW_USER : EACH_USER, owner.id().toString());
        rateLimiter.check(ALL, "all");
    }

    /**
     * Sends an email, or nothing when this person got one already.
     *
     * @param isCounted false for a person who was added by username. This person finds the thing also without an email
     */
    void sendOnce(UUID ownerId, String address, boolean isCounted, Runnable email) {
        boolean hasEmailLeft =
                isCounted || (rateLimiter.tryOnce(EACH_USER, ownerId.toString()) && rateLimiter.tryOnce(ALL, "all"));

        if (hasEmailLeft && rateLimiter.tryOnce(EACH_INBOX, address)) {
            rateLimiter.runOnce(SAME_PERSON, ownerId + " " + address, email);
        }
    }

    private static boolean isNew(Account account) {
        return account.createdAt().isAfter(Instant.now().minus(NEW_ACCOUNT));
    }
}
