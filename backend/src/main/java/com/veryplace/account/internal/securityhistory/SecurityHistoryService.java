package com.veryplace.account.internal.securityhistory;

import com.veryplace.account.SecurityEventResponse;
import com.veryplace.account.SecurityEventsResponse;
import com.veryplace.account.internal.persistence.SecurityEventEntity;
import com.veryplace.account.internal.persistence.SecurityEventRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Shows what happened with the security of an account, to its owner and to the admin. */
@Service
@RequiredArgsConstructor
public class SecurityHistoryService {

    private static final int PAGE_SIZE = 20;

    private final SecurityEventRepository events;

    /** @param cursor the last entry of the page before. Null for the first page */
    @Transactional(readOnly = true)
    public SecurityEventsResponse findPage(UUID accountId, UUID cursor) {
        // One more than we show, so we know if there is another page.
        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<SecurityEventEntity> found =
                cursor == null ? events.findNewest(accountId, limit) : events.findOlderThan(accountId, cursor, limit);

        List<SecurityEventResponse> items = found.stream()
                .limit(PAGE_SIZE)
                .map(SecurityHistoryService::describe)
                .toList();
        UUID nextCursor = found.size() > PAGE_SIZE ? items.getLast().id() : null;

        return new SecurityEventsResponse(items, nextCursor);
    }

    private static SecurityEventResponse describe(SecurityEventEntity event) {
        return new SecurityEventResponse(
                event.getId(), event.getKind(), event.getBrowser(), event.getSystem(), event.getCreatedAt());
    }
}
