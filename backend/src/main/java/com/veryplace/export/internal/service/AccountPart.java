package com.veryplace.export.internal.service;

import com.veryplace.account.AccountExport;
import com.veryplace.account.SecurityEventsResponse;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** The account itself comes first. */
@Component
@Order(1)
@RequiredArgsConstructor
class AccountPart implements ExportPart {

    private final AccountExport accounts;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJson("account", accounts.find(accountId));

        files.addJsonList(
                "security-history",
                ExportPages.read(
                        cursor -> accounts.findSecurityEvents(accountId, cursor),
                        SecurityEventsResponse::items,
                        SecurityEventsResponse::nextCursor));

        if (accounts.hasPhoto(accountId)) {
            files.addFile(new ExportName(List.of(), "photo", ".jpg"), () -> accounts.openPhoto(accountId));
        }
    }
}
