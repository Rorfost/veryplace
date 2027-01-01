package com.veryplace.sharing.internal.visitors;

import com.veryplace.account.AccountService;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultReportedItems implements ReportedItems {

    /** "/s/k7m2xq9r" has a code or the name of a guest. "/s/raj/my-guide" has a username and a name. */
    private static final Pattern LINK = Pattern.compile("/s/([\\w-]{1,50})(?:/([\\w-]{1,50}))?");

    private final SharedItemFinder finder;
    private final SharedItemRepository items;
    private final LinkService links;
    private final AccountService accounts;

    @Override
    public ReportedItem find(String link, String visitorAddress) {
        Matcher parts = LINK.matcher(link);

        if (!parts.matches()) {
            throw new SharedItemNotFoundException();
        }

        SharedItemEntity item = parts.group(2) == null
                ? finder.findByCode(parts.group(1), visitorAddress)
                : finder.findByName(parts.group(1), parts.group(2), visitorAddress);

        if (item.isBlocked()) {
            throw new SharedItemBlockedException();
        }

        return describe(item);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReportedItem> find(UUID itemId) {
        return items.findById(itemId).map(this::describe);
    }

    private ReportedItem describe(SharedItemEntity item) {
        return new ReportedItem(
                item.getId(),
                item.getKind(),
                item.getAccountId(),
                item.getPublicPath(),
                findStatus(item),
                item.getBlockReason(),
                item.getPasswordHash() != null,
                item.getKind() == SharedItemKind.LINK ? links.findTargetUrl(item.getId()) : null);
    }

    private SharedItemStatus findStatus(SharedItemEntity item) {
        boolean isOwnerGone =
                !item.isFromGuest() && accounts.findById(item.getAccountId()).isEmpty();

        return isOwnerGone && !item.isBlocked() ? SharedItemStatus.TURNED_OFF : item.getStatus();
    }
}
