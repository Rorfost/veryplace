package com.veryplace.common;

/**
 * Stops one person from doing something too often. All copies of the backend share the same numbers.
 *
 * <p>It uses its own database connection, so do not call it inside a transaction.
 */
public interface RateLimiter {

    /**
     * Counts one try. Use it when the user should see an error.
     *
     * @param who for example an account ID or {@link ClientAddress}
     * @throws TooManyRequestsException when there are no tries left
     */
    void check(RateLimit limit, String who);

    /** Counts one try and returns false when there are no tries left. Use it when the user should not see an error. */
    boolean tryOnce(RateLimit limit, String who);

    /** Takes back one counted try. Use it when only failed tries should count, such as wrong passwords. */
    void giveBack(RateLimit limit, String who);

    /**
     * Does the work, or returns false when there are no tries left. Work that fails does not count, so the next try is
     * possible at once. Use it for an email that must not get lost.
     */
    default boolean runOnce(RateLimit limit, String who, Runnable work) {
        if (!tryOnce(limit, who)) {
            return false;
        }

        try {
            work.run();
        } catch (RuntimeException exception) {
            giveBack(limit, who);
            throw exception;
        }

        return true;
    }
}
