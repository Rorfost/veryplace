package com.veryplace.common.internal.ratelimit;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.common.TooManyRequestsException;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.TimeMeter;
import io.github.bucket4j.distributed.BucketProxy;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.postgresql.Bucket4jPostgreSQL;
import io.github.bucket4j.postgresql.PostgreSQLSelectForUpdateBasedProxyManager;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Keeps the numbers in PostgreSQL, with Bucket4j. Each person has a "bucket" of tries for each limit. A try takes one
 * out, and the bucket slowly fills up again.
 */
class DefaultRateLimiter implements RateLimiter {

    private static final int DELETE_AT_ONCE = 1000;

    private final PostgreSQLSelectForUpdateBasedProxyManager<byte[]> buckets;

    DefaultRateLimiter(DataSource database, TimeMeter clock) {
        this.buckets = Bucket4jPostgreSQL.selectForUpdateBasedBuilder(database)
                .primaryKeyMapper(PreparedStatement::setBytes)
                .table("rate_limits")
                .idColumn("id")
                .stateColumn("state")
                .expiresAtColumn("expires_at")
                // A full bucket is the same as no bucket, so its row can go.
                .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(Duration.ZERO))
                .clientClock(clock)
                .build();
    }

    @Override
    public void check(RateLimit limit, String who) {
        ConsumptionProbe result = countOneTry(limit, who);

        if (!result.isConsumed()) {
            throw new TooManyRequestsException(Duration.ofNanos(result.getNanosToWaitForRefill()));
        }
    }

    @Override
    public boolean tryOnce(RateLimit limit, String who) {
        return countOneTry(limit, who).isConsumed();
    }

    @Override
    public void giveBack(RateLimit limit, String who) {
        // Never more than a full bucket.
        bucketOf(limit, who).addTokens(1);
    }

    /** Runs in every copy of the backend. They skip the rows that another copy is already deleting. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    void deleteOldRows() {
        int deleted;

        do {
            deleted = buckets.removeExpired(DELETE_AT_ONCE);
        } while (deleted == DELETE_AT_ONCE);
    }

    private ConsumptionProbe countOneTry(RateLimit limit, String who) {
        return bucketOf(limit, who).tryConsumeAndReturnRemaining(1);
    }

    private BucketProxy bucketOf(RateLimit limit, String who) {
        // The limit is part of the ID with its numbers, so changed numbers work at once.
        byte[] id = Sha256.hash(limit + " " + who);

        BucketConfiguration configuration = BucketConfiguration.builder()
                .addLimit(bandwidth -> bandwidth.capacity(limit.times()).refillGreedy(limit.times(), limit.period()))
                .build();

        return buckets.builder().build(id, () -> configuration);
    }
}
