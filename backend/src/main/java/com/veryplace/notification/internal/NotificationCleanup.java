package com.veryplace.notification.internal;

import com.veryplace.common.BackgroundJob;
import com.veryplace.notification.internal.persistence.NotificationRepository;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class NotificationCleanup {

    private static final Duration KEPT_FOR = Duration.ofDays(90);

    private final NotificationRepository notifications;

    @BackgroundJob("delete-old-notifications")
    @Transactional
    public void deleteOld() {
        notifications.deleteOlderThan(Instant.now().minus(KEPT_FOR));
    }
}
