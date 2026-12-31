package com.veryplace.files.internal.service;

import com.veryplace.account.AccountDataRemover;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.SharingService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Nobody can open the files anymore, and {@link FileCleanup} deletes their content a little later. Only their rows know
 * where the content is, so they stay until then.
 */
@Component
@Order(FileRemover.BEFORE_THE_LINKS)
@RequiredArgsConstructor
class FileRemover implements AccountDataRemover {

    /** Later, nobody knows anymore which links were blocked. */
    static final int BEFORE_THE_LINKS = 1;

    private final FileRepository files;
    private final SharingService sharing;

    @Override
    public void removeAll(UUID accountId) {
        List<UUID> blockedLinks = sharing.findBlocked(accountId);

        if (!blockedLinks.isEmpty()) {
            files.rememberBlockedForever(blockedLinks);
            files.blockForever(blockedLinks);
        }

        files.deleteAllForever(accountId);
        files.forgetUploader(accountId, SOMEBODY_WHO_LEFT);
    }
}
