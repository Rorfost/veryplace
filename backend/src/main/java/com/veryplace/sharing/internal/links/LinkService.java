package com.veryplace.sharing.internal.links;

import com.veryplace.common.FrontendProperties;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.internal.persistence.ShortLinkEntity;
import com.veryplace.sharing.internal.persistence.ShortLinkRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Short links. */
@Service
@RequiredArgsConstructor
public class LinkService {

    private final TargetUrls targetUrls;
    private final SharingService sharing;
    private final ShortLinkRepository links;
    private final FrontendProperties frontend;

    /** The same address twice gives two links, because each one has its own rules. */
    @Transactional
    LinkResponse create(UUID accountId, CreateLinkRequest request) {
        String targetUrl = targetUrls.clean(request.targetUrl());
        AccessRules rules = new AccessRules(request.expiresAt(), request.password(), request.maxOpens());

        SharedItem item = sharing.share(accountId, SharedItemKind.LINK, request.name(), rules);
        links.save(new ShortLinkEntity(item.id(), targetUrl));

        return new LinkResponse(
                item.id(),
                frontend.addressOf(item.path()),
                targetUrl,
                request.expiresAt(),
                request.password() != null,
                request.maxOpens(),
                item.createdAt());
    }

    /** Call {@link SharingService#open} before, because it checks if the visitor may see this. */
    public String findTargetUrl(UUID itemId) {
        return links.findById(itemId).orElseThrow().getTargetUrl();
    }
}
