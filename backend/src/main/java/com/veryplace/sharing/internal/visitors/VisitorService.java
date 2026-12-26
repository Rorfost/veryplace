package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.OpenRules;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.links.WebsiteChecks;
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
    private final WebsiteChecks websites;
    private final TextService texts;
    private final SecretService secrets;

    /**
     * Opens a link at once when the visitor needs no password and the open uses nothing up. Otherwise it counts nothing,
     * so previews of chat apps and reloading the page are harmless.
     *
     * <p>A link of a guest never opens at once. The visitor first sees where it goes.
     *
     * <p>Every other kind has a page of ours, and this page opens it.
     */
    SharedItemResponse look(SharedItemEntity item, Visitor visitor) {
        checkWebsite(item);

        OpenRules rules = sharing.look(item.getId());
        boolean isLink = item.getKind() == SharedItemKind.LINK;
        String website = isLink && item.isFromGuest() ? links.findWebsite(item.getId()) : null;
        boolean opensAtOnce = isLink && website == null && !rules.hasPassword() && !rules.hasOpenLimit();

        String targetUrl = opensAtOnce ? count(item, null, visitor).targetUrl() : null;

        return new SharedItemResponse(item.getKind(), rules.hasPassword(), rules.hasOpenLimit(), website, targetUrl);
    }

    OpenedItemResponse open(SharedItemEntity item, String password, Visitor visitor) {
        checkWebsite(item);

        return count(item, password, visitor);
    }

    private OpenedItemResponse count(SharedItemEntity item, String password, Visitor visitor) {
        return sharing.open(item.getId(), password, visitor, () -> findContent(item));
    }

    /** Before the rules, so a link that was dangerous can open again when its website is fine. */
    private void checkWebsite(SharedItemEntity item) {
        if (item.getKind() == SharedItemKind.LINK) {
            websites.checkAgain(item.getId());
        }
    }

    private OpenedItemResponse findContent(SharedItemEntity item) {
        return switch (item.getKind()) {
            case LINK -> OpenedItemResponse.link(links.findTargetUrl(item.getId()));
            case TEXT -> OpenedItemResponse.text(texts.findOpened(item.getId()));
            case SECRET -> OpenedItemResponse.secret(secrets.takeEncryptedText(item.getId()));
        };
    }
}
