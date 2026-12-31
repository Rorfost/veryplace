package com.veryplace.sharing.internal.links;

import com.veryplace.sharing.dashboard.WorkingLink;
import com.veryplace.sharing.dashboard.WorkingLinks;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DefaultWorkingLinks implements WorkingLinks {

    private final LinkService links;

    @Override
    public List<WorkingLink> findNewest(UUID accountId, int max) {
        return links.findPage(accountId, null, null, true, null).items().stream()
                .limit(max)
                .map(DefaultWorkingLinks::toWorkingLink)
                .toList();
    }

    private static WorkingLink toWorkingLink(LinkResponse link) {
        return new WorkingLink(
                link.id(),
                link.shortUrl(),
                link.targetUrl(),
                link.expiresAt(),
                link.maxOpens(),
                link.openCount(),
                link.createdAt());
    }
}
