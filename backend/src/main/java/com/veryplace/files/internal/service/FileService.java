package com.veryplace.files.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.ShareLink;
import com.veryplace.storage.FileStorage;
import com.veryplace.trash.TrashTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.unit.DataSize;

/** The files that a user already has. A new file goes through {@link UploadService}. */
@Service
@RequiredArgsConstructor
public class FileService {

    private static final int PAGE_SIZE = 20;

    /** Every download uses the traffic of our storage service. High enough to load a big photo album again. */
    private static final RateLimit DOWNLOADS_PER_HOUR = new RateLimit("file-download", 300, Duration.ofHours(1));

    private final FileRepository files;
    private final FileShareService shares;
    private final FileDownloads downloads;
    private final FileStorage storage;
    private final DefaultStorageLimits limits;
    private final RateLimiter rateLimiter;
    private final AccessService access;

    /** @param cursor the last file of the page before. Empty for the first page */
    @Transactional(readOnly = true)
    public FilePage findPage(UUID accountId, UUID cursor) {
        // One more than a page has, so we know if there is a next page.
        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<FileEntity> found =
                cursor == null ? files.findNewest(accountId, limit) : files.findOlderThan(accountId, cursor, limit);

        List<FileEntity> page = found.stream().limit(PAGE_SIZE).toList();
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().getId() : null;

        return new FilePage(describeAll(accountId, page), nextCursor);
    }

    @Transactional(readOnly = true)
    public FileDetails find(UUID accountId, UUID fileId) {
        return describe(findEntity(accountId, fileId));
    }

    /** Do not call it inside a transaction, because the visitor may need minutes to read the content. */
    public OpenedFile open(UUID accountId, UUID fileId) {
        rateLimiter.check(DOWNLOADS_PER_HOUR, accountId.toString());

        FileEntity file = findEntity(accountId, fileId);

        return accountId.equals(file.getAccountId()) ? downloads.openForOwner(file) : downloads.openForVisitor(file);
    }

    @Transactional(readOnly = true)
    public FileUsage findUsage(UUID accountId) {
        DataSize max = limits.findMaxOf(accountId);
        Instant oldestDeletion = TrashTime.oldestDeletion();

        return new FileUsage(
                storage.isOn(),
                files.countBytesOf(accountId, UploadService.failedBefore(), oldestDeletion),
                files.countBytesInTheTrashOf(accountId, oldestDeletion),
                max == null ? null : max.toBytes());
    }

    @Transactional
    public FileDetails rename(UUID accountId, UUID fileId, String newName) {
        FileEntity file = findAndLock(accountId, fileId);

        if (file.getSharedItemId() != null && ProgramNames.isProgram(newName)) {
            throw new ProgramNotShareableException();
        }

        file.rename(newName);

        return describe(file);
    }

    /** The content stays in the storage, so the owner can restore the file. */
    @Transactional
    public void moveToTrash(UUID accountId, UUID fileId) {
        findAndLock(accountId, fileId).moveToTrash();
    }

    /**
     * Its link works again too, with the same rules. A file that is not in the trash stays as it is, so the browser can
     * safely ask two times.
     */
    @Transactional
    public FileDetails restore(UUID accountId, UUID fileId) {
        files.takeOutOfTrash(fileId, accountId, TrashTime.oldestDeletion());

        return describe(findAndLock(accountId, fileId));
    }

    private FileDetails describe(FileEntity file) {
        return describeAll(file.getAccountId(), List.of(file)).getFirst();
    }

    private List<FileDetails> describeAll(UUID accountId, List<FileEntity> found) {
        Map<UUID, ShareLink> links = shares.findLinks(accountId, found);

        return found.stream()
                .map(file -> new FileDetails(
                        file, file.getSharedItemId() == null ? null : links.get(file.getSharedItemId())))
                .toList();
    }

    private FileEntity findEntity(UUID accountId, UUID fileId) {
        return access.open(accountId, files.findOfAnybody(fileId), Right.VIEW).orElseThrow(FileNotFoundException::new);
    }

    /** Two changes at the same moment must wait for each other. Otherwise a new name could undo the deletion. */
    private FileEntity findAndLock(UUID accountId, UUID fileId) {
        return files.findAndLockByIdAndAccountId(fileId, accountId).orElseThrow(FileNotFoundException::new);
    }
}
