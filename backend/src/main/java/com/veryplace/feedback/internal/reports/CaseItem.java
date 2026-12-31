package com.veryplace.feedback.internal.reports;

import com.veryplace.feedback.ReportedKind;
import com.veryplace.profiles.ReportedProfile;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.SharedItemStatus;
import java.util.UUID;

/**
 * What a case is about, as it is now. The parameters are the same as in {@link ReportedItem}.
 *
 * @param id for a profile, the account
 */
record CaseItem(
        UUID id,
        ReportedKind kind,
        UUID ownerId,
        String path,
        SharedItemStatus status,
        BlockReason blockReason,
        boolean hasPassword,
        String targetUrl) {

    static CaseItem from(ReportedItem item) {
        return new CaseItem(
                item.id(),
                ReportedKind.of(item.kind()),
                item.ownerId(),
                item.path(),
                item.status(),
                item.blockReason(),
                item.hasPassword(),
                item.targetUrl());
    }

    static CaseItem from(ReportedProfile profile) {
        return new CaseItem(
                profile.accountId(),
                ReportedKind.PROFILE,
                profile.accountId(),
                profile.path(),
                profile.status(),
                profile.blockReason(),
                false,
                null);
    }
}
