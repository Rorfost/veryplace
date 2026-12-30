package com.veryplace.feedback.internal.reports;

import com.veryplace.collections.ReportedThings;
import com.veryplace.feedback.internal.persistence.ReportCaseEntity;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import com.veryplace.sharing.SharedItemStatus;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Finds what a case is about, as it is now. Most cases are about a public link. The others are about a thing that somebody
 * reported who has access to it, and this thing may have no link.
 */
@Component
@RequiredArgsConstructor
class CaseItems {

    private final ReportedItems items;
    private final ReportedThings things;

    /** Empty when its owner deleted it. */
    Optional<ReportedItem> find(ReportCaseEntity reportCase) {
        return reportCase.isAboutThing() ? findThing(reportCase) : items.find(reportCase.getSharedItemId());
    }

    private Optional<ReportedItem> findThing(ReportCaseEntity reportCase) {
        // First this one, so the admin can undo the block also after the thing is gone.
        Optional<ReportedItem> blocked = Optional.ofNullable(reportCase.getThingLinkId())
                .flatMap(items::find)
                .filter(link -> link.status() == SharedItemStatus.BLOCKED);

        if (blocked.isPresent() || findName(reportCase).isEmpty()) {
            return blocked;
        }

        return Optional.of(
                things.findLink(reportCase.getItemOwnerId(), reportCase.getItemKind(), reportCase.getThingId())
                        .flatMap(items::find)
                        .filter(CaseItems::canTheAdminSeeIt)
                        .orElseGet(() -> withoutLink(reportCase)));
    }

    /** The admin sees only what every visitor can see. So a link that is off looks like no link. */
    private static boolean canTheAdminSeeIt(ReportedItem link) {
        return link.status() == SharedItemStatus.ACTIVE || link.status() == SharedItemStatus.BLOCKED;
    }

    private static ReportedItem withoutLink(ReportCaseEntity reportCase) {
        return new ReportedItem(
                reportCase.getThingId(),
                reportCase.getItemKind(),
                reportCase.getItemOwnerId(),
                null,
                SharedItemStatus.TURNED_OFF,
                null,
                false,
                null);
    }

    /** Only for an email to the owner. Empty when the case is about a link, or when the thing is gone. */
    Optional<String> findName(ReportCaseEntity reportCase) {
        return reportCase.isAboutThing()
                ? things.findName(reportCase.getItemOwnerId(), reportCase.getItemKind(), reportCase.getThingId())
                : Optional.empty();
    }

    /** The link that stops the item when we block it. Call it in the transaction that blocks it. */
    UUID findLinkToBlock(ReportCaseEntity reportCase) {
        if (!reportCase.isAboutThing()) {
            return reportCase.getSharedItemId();
        }

        UUID linkId =
                things.findOrMakeLink(reportCase.getItemOwnerId(), reportCase.getItemKind(), reportCase.getThingId());
        reportCase.rememberBlockedLink(linkId);

        return linkId;
    }
}
