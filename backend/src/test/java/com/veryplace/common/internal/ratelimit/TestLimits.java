package com.veryplace.common.internal.ratelimit;

import com.veryplace.common.RateLimit;
import org.springframework.boot.test.context.TestComponent;

/** Takes many tries at once, because sending hundreds of requests to reach a limit is slow. */
@TestComponent
public class TestLimits {

    private final DefaultRateLimiter limiter;

    TestLimits(DefaultRateLimiter limiter) {
        this.limiter = limiter;
    }

    /** @param who as in the code that has this limit, such as the ID of the user or the network address */
    public void useUp(RateLimit limit, String who) {
        limiter.bucketOf(limit, who).tryConsumeAsMuchAsPossible();
    }

    /** @param tries how many are still possible after this. Use it before the first try. */
    public void leave(int tries, RateLimit limit, String who) {
        var bucket = limiter.bucketOf(limit, who);

        bucket.tryConsume(bucket.getAvailableTokens() - tries);
    }
}
