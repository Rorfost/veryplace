package com.veryplace.account.internal.shared;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.account.internal.persistence.SecurityEventEntity;
import com.veryplace.account.internal.persistence.SecurityEventRepository;
import com.veryplace.common.Browser;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Remembers what happened with the security of an account, so its owner can see it. */
@Component
@RequiredArgsConstructor
public class SecurityHistory {

    private static final Duration KEPT_FOR = Duration.ofDays(90);

    private final SecurityEventRepository events;

    /** Spring always gives us the request that runs right now. A background job has none and cannot use this class. */
    private final HttpServletRequest currentRequest;

    /**
     * Saves what the user of this request did.
     *
     * <p>Call it inside the transaction of the change. Then both are saved, or none of them.
     */
    @Transactional
    public void record(UUID accountId, SecurityEventKind kind) {
        events.save(new SecurityEventEntity(accountId, kind, Browser.of(currentRequest)));
    }

    /** Saves what the admin did with this account. It has no browser, because the user would not know that one. */
    @Transactional
    public void recordOurChange(UUID accountId, SecurityEventKind kind) {
        events.save(new SecurityEventEntity(accountId, kind, new Browser(null, null)));
    }

    /** Runs in every copy of the backend. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void deleteOld() {
        events.deleteOlderThan(Instant.now().minus(KEPT_FOR));
    }
}
