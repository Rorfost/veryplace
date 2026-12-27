package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.persistence.SharedItemEntity;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DefaultReportedItems implements ReportedItems {

    /** "/s/k7m2xq9r" has a code or the name of a guest. "/s/raj/my-trip" has a username and a name. */
    private static final Pattern LINK = Pattern.compile("/s/([\\w-]{1,50})(?:/([\\w-]{1,50}))?");

    private final SharedItemFinder items;
    private final LinkService links;

    @Override
    public ReportedItem find(String link, String visitorAddress) {
        Matcher parts = LINK.matcher(link);

        if (!parts.matches()) {
            throw new SharedItemNotFoundException();
        }

        SharedItemEntity item = parts.group(2) == null
                ? items.findByCode(parts.group(1), visitorAddress)
                : items.findByName(parts.group(1), parts.group(2), visitorAddress);

        if (item.isBlocked()) {
            throw new SharedItemBlockedException();
        }

        String targetUrl = item.getKind() == SharedItemKind.LINK ? links.findTargetUrl(item.getId()) : null;

        return new ReportedItem(item.getId(), item.getKind(), item.getAccountId(), targetUrl);
    }
}
