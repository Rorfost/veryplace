package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.OpenRules;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import com.veryplace.sharing.internal.secrets.SecretService;
import com.veryplace.sharing.internal.texts.TextService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Opens shared items for everyone who has the link. */
@Service
@RequiredArgsConstructor
class VisitorService {

    private final SharingService sharing;
    private final LinkService links;
    private final TextService texts;
    private final SecretService secrets;

    /**
     * Opens a link at once when the visitor needs no password and the open uses nothing up. Otherwise it counts nothing,
     * so previews of chat apps and reloading the page are harmless.
     *
     * <p>Every other kind has a page of ours, and this page opens it.
     */
    SharedItemResponse look(SharedItemEntity item, Visitor visitor) {
        OpenRules rules = sharing.look(item.getId());
        boolean opensAtOnce = item.getKind() == SharedItemKind.LINK && !rules.hasPassword() && !rules.hasOpenLimit();

        String targetUrl = opensAtOnce ? open(item, null, visitor).targetUrl() : null;

        return new SharedItemResponse(item.getKind(), rules.hasPassword(), rules.hasOpenLimit(), targetUrl);
    }

    OpenedItemResponse open(SharedItemEntity item, String password, Visitor visitor) {
        return sharing.open(item.getId(), password, visitor, () -> findContent(item));
    }

    private OpenedItemResponse findContent(SharedItemEntity item) {
        return switch (item.getKind()) {
            case LINK -> OpenedItemResponse.link(links.findTargetUrl(item.getId()));
            case TEXT -> OpenedItemResponse.text(texts.findOpened(item.getId()));
            case SECRET -> OpenedItemResponse.secret(secrets.takeEncryptedText(item.getId()));
        };
    }
}
