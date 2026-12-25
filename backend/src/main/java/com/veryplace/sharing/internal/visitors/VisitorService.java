package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.OpenRules;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Opens shared items for everyone who has the link. */
@Service
@RequiredArgsConstructor
class VisitorService {

    private final SharingService sharing;
    private final LinkService links;

    /**
     * Opens the item at once when the visitor needs no password and the open uses nothing up. Otherwise it counts
     * nothing, so previews of chat apps and reloading the page are harmless.
     */
    SharedItemResponse look(SharedItemEntity item, Visitor visitor) {
        OpenRules rules = sharing.look(item.getId());

        if (rules.hasPassword() || rules.hasOpenLimit()) {
            return new SharedItemResponse(rules.hasPassword(), rules.hasOpenLimit(), null);
        }

        return new SharedItemResponse(false, false, open(item, null, visitor).targetUrl());
    }

    OpenedItemResponse open(SharedItemEntity item, String password, Visitor visitor) {
        sharing.open(item.getId(), password, visitor);

        return switch (item.getKind()) {
            case LINK -> new OpenedItemResponse(links.findTargetUrl(item.getId()));
        };
    }
}
