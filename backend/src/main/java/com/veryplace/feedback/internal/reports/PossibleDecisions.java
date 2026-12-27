package com.veryplace.feedback.internal.reports;

import com.veryplace.feedback.CaseDecision;
import com.veryplace.feedback.WorkStatus;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.ReportedItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Says what the admin can decide about a reported item. The website shows a button for each of them. */
final class PossibleDecisions {

    private PossibleDecisions() {}

    /** @param item empty when its owner deleted it */
    static List<CaseDecision> find(WorkStatus status, Optional<ReportedItem> item) {
        boolean isOpen = status != WorkStatus.RESOLVED;

        if (item.isEmpty()) {
            return isOpen ? List.of(CaseDecision.ITEM_GONE) : List.of();
        }

        BlockReason blockReason = item.get().blockReason();

        // Our automatic check removes its own block again when the website is fine. So the admin can take its place,
        // but not turn the item on.
        boolean didAPersonBlockIt = blockReason != null && blockReason != BlockReason.DANGEROUS_WEBSITE;

        var possible = new ArrayList<CaseDecision>();

        if (isOpen || !didAPersonBlockIt) {
            possible.add(CaseDecision.TURNED_OFF);
        }

        if (isOpen && blockReason == null) {
            possible.add(CaseDecision.NOTHING_WRONG);
        }

        if (didAPersonBlockIt) {
            possible.add(CaseDecision.TURNED_ON);
        }

        return possible;
    }
}
