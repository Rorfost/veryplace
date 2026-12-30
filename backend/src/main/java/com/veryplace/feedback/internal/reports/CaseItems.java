package com.veryplace.feedback.internal.reports;

import com.veryplace.collections.ReportedThings;
import com.veryplace.feedback.ReportedKind;
import com.veryplace.feedback.internal.persistence.ReportCaseEntity;
import com.veryplace.profiles.ReportedProfiles;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.ReportedItems;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Finds and stops what a case is about. Most cases are about a public link. The others are about a thing that somebody
 * reported who has access to it, and this thing may have no link, or about a public profile.
 */
@Component
@RequiredArgsConstructor
class CaseItems {

    private final ReportedItems items;
    private final ReportedThings things;
    private final ReportedProfiles profiles;
    private final SharingService sharing;

    /** Empty when its owner deleted it. */
    Optional<CaseItem> find(ReportCaseEntity reportCase) {
        if (reportCase.isAboutProfile()) {
            return profiles.find(reportCase.getThingId()).map(CaseItem::from);
        }

        return reportCase.isAboutThing() ? findThing(reportCase) : findLink(reportCase.getSharedItemId());
    }

    private Optional<CaseItem> findLink(UUID linkId) {
        return items.find(linkId).map(CaseItem::from);
    }

    private Optional<CaseItem> findThing(ReportCaseEntity reportCase) {
        // First this one, so the admin can undo the block also after the thing is gone.
        Optional<CaseItem> blocked = Optional.ofNullable(reportCase.getThingLinkId())
                .flatMap(this::findLink)
                .filter(link -> link.status() == SharedItemStatus.BLOCKED);

        if (blocked.isPresent() || findName(reportCase).isEmpty()) {
            return blocked;
        }

        return Optional.of(
                things.findLink(reportCase.getItemOwnerId(), sharedKindOf(reportCase), reportCase.getThingId())
                        .flatMap(this::findLink)
                        .filter(CaseItems::canTheAdminSeeIt)
                        .orElseGet(() -> withoutLink(reportCase)));
    }

    /** The admin sees only what every visitor can see. So a link that is off looks like no link. */
    private static boolean canTheAdminSeeIt(CaseItem link) {
        return link.status() == SharedItemStatus.ACTIVE || link.status() == SharedItemStatus.BLOCKED;
    }

    private static CaseItem withoutLink(ReportCaseEntity reportCase) {
        return new CaseItem(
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
                ? things.findName(reportCase.getItemOwnerId(), sharedKindOf(reportCase), reportCase.getThingId())
                : Optional.empty();
    }

    void block(ReportCaseEntity reportCase, BlockReason reason) {
        if (reportCase.isAboutProfile()) {
            profiles.block(reportCase.getThingId(), reason);
        } else {
            sharing.block(findLinkToBlock(reportCase), reason);
        }
    }

    void unblock(CaseItem item) {
        if (item.kind() == ReportedKind.PROFILE) {
            profiles.unblock(item.id());
        } else {
            sharing.unblock(item.id());
        }
    }

    private static SharedItemKind sharedKindOf(ReportCaseEntity reportCase) {
        return SharedItemKind.valueOf(reportCase.getItemKind().name());
    }

    /** The link that stops the item when we block it. */
    private UUID findLinkToBlock(ReportCaseEntity reportCase) {
        if (!reportCase.isAboutThing()) {
            return reportCase.getSharedItemId();
        }

        UUID linkId =
                things.findOrMakeLink(reportCase.getItemOwnerId(), sharedKindOf(reportCase), reportCase.getThingId());
        reportCase.rememberBlockedLink(linkId);

        return linkId;
    }
}
