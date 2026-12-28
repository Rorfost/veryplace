package com.veryplace.feedback.internal.messages;

import com.veryplace.common.Browser;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.feedback.internal.persistence.FeedbackEntity;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class FeedbackService {

    private static final RateLimit PER_HOUR = new RateLimit("feedback-hour", 5, Duration.ofHours(1));
    private static final RateLimit PER_DAY = new RateLimit("feedback-day", 20, Duration.ofDays(1));

    private final FeedbackRepository feedback;
    private final RateLimiter rateLimiter;

    /** Returns the ID of the message. */
    UUID send(UUID accountId, FeedbackRequest request, Browser browser) {
        rateLimiter.check(PER_HOUR, accountId.toString());
        rateLimiter.check(PER_DAY, accountId.toString());

        FeedbackEntity message = new FeedbackEntity(accountId, request.kind(), request.message());
        message.addPlace(request.page(), browser, request.windowWidth(), request.windowHeight());

        return feedback.save(message).getId();
    }
}
