package com.veryplace.files.internal.service;

import com.veryplace.common.FrontendProperties;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The links that owners make for their files. {@link SharingService} has all rules, so a file works like a text. */
@Service
@RequiredArgsConstructor
public class FileShareService {

    private final FileRepository files;
    private final SharingService sharing;
    private final FrontendProperties frontend;

    /** @param name the end of the link. {@code null} gives a link with only a code */
    @Transactional
    public ShareLink share(UUID accountId, UUID fileId, String name, AccessRules rules) {
        // The lock makes sure that two clicks at the same moment do not make two links.
        FileEntity file = findAndLock(accountId, fileId);

        if (!findLinks(accountId, List.of(file)).isEmpty()) {
            throw new FileAlreadySharedException();
        }

        if (ProgramNames.isProgram(file.getName())) {
            throw new ProgramNotShareableException();
        }

        // Otherwise the owner could upload a blocked file again, or share it from another account.
        if (files.isBlockedForever(file.getSha256())
                || sharing.isAnyBlocked(files.findLinksWithContent(file.getSha256()))) {
            throw new FileBlockedException();
        }

        SharedItem item = sharing.share(accountId, SharedItemKind.FILE, fileId, name, rules);
        file.share(item.id());

        return describe(item);
    }

    @Transactional
    public ShareLink change(UUID accountId, UUID fileId, RuleChanges changes) {
        return describe(sharing.change(accountId, findLinkId(accountId, fileId), changes));
    }

    /** Deletes the link and its numbers. The file stays, and is private again when it has no other link. */
    @Transactional
    public void stop(UUID accountId, UUID fileId) {
        FileEntity file = findAndLock(accountId, fileId);

        sharing.delete(accountId, linkIdOf(file));

        SharedItem next = sharing.findLinksTo(accountId, List.of(fileId)).get(fileId);
        file.share(next == null ? null : next.id());
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse findAnalytics(UUID accountId, UUID fileId, int days, ZoneId timeZone) {
        return sharing.findAnalytics(accountId, findLinkId(accountId, fileId), days, timeZone);
    }

    /** The link with the code. It stays the same when the user changes the name. */
    @Transactional(readOnly = true)
    public String findCodeUrl(UUID accountId, UUID fileId) {
        SharedItem item = sharing.find(accountId, findLinkId(accountId, fileId));

        return frontend.addressOf(item.codePath());
    }

    /** Asks for all links at once. A private file is not in the result. */
    Map<UUID, ShareLink> findLinks(UUID accountId, Collection<FileEntity> found) {
        List<UUID> itemIds = found.stream()
                .map(FileEntity::getSharedItemId)
                .filter(Objects::nonNull)
                .toList();

        if (itemIds.isEmpty()) {
            return Map.of();
        }

        return sharing.findAll(accountId, itemIds).stream().collect(Collectors.toMap(SharedItem::id, this::describe));
    }

    private ShareLink describe(SharedItem item) {
        return new ShareLink(item, frontend.addressOf(item.path()));
    }

    private UUID findLinkId(UUID accountId, UUID fileId) {
        return linkIdOf(files.findByIdAndAccountId(fileId, accountId).orElseThrow(FileNotFoundException::new));
    }

    private static UUID linkIdOf(FileEntity file) {
        if (file.getSharedItemId() == null) {
            throw new FileNotSharedException();
        }

        return file.getSharedItemId();
    }

    private FileEntity findAndLock(UUID accountId, UUID fileId) {
        return files.findAndLockByIdAndAccountId(fileId, accountId).orElseThrow(FileNotFoundException::new);
    }
}
