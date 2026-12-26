package com.veryplace.files.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.storage.FileStorage;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The files that a user already has. A new file goes through {@link UploadService}. */
@Service
@RequiredArgsConstructor
public class FileService {

    private static final int PAGE_SIZE = 20;

    /** Every download uses the traffic of our storage service. High enough to load a big photo album again. */
    private static final RateLimit DOWNLOADS_PER_HOUR = new RateLimit("file-download", 300, Duration.ofHours(1));

    private final FileRepository files;
    private final FileStorage storage;
    private final RateLimiter rateLimiter;

    /** @param cursor the last file of the page before. Empty for the first page */
    public FilePage findPage(UUID accountId, UUID cursor) {
        // One more than a page has, so we know if there is a next page.
        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<FileEntity> found =
                cursor == null ? files.findNewest(accountId, limit) : files.findOlderThan(accountId, cursor, limit);

        if (found.size() <= PAGE_SIZE) {
            return new FilePage(found, null);
        }

        List<FileEntity> page = found.subList(0, PAGE_SIZE);

        return new FilePage(page, page.getLast().getId());
    }

    public FileEntity find(UUID accountId, UUID fileId) {
        return files.findByIdAndAccountId(fileId, accountId).orElseThrow(FileNotFoundException::new);
    }

    /** Do not call it inside a transaction, because the visitor may need minutes to read the content. */
    public OpenedFile open(UUID accountId, UUID fileId) {
        rateLimiter.check(DOWNLOADS_PER_HOUR, accountId.toString());

        FileEntity file = find(accountId, fileId);

        if (!storage.isOn()) {
            throw new FilesOffException();
        }

        return new OpenedFile(
                file.getName(), file.getContentType(), file.getSizeBytes(), storage.open(file.getStorageKey()));
    }

    @Transactional
    public FileEntity rename(UUID accountId, UUID fileId, String newName) {
        FileEntity file = findAndLock(accountId, fileId);

        file.rename(newName);

        return file;
    }

    /** The content stays in the storage, so the owner can restore the file. */
    @Transactional
    public void moveToTrash(UUID accountId, UUID fileId) {
        findAndLock(accountId, fileId).moveToTrash();
    }

    /** Two changes at the same moment must wait for each other. Otherwise a new name could undo the deletion. */
    private FileEntity findAndLock(UUID accountId, UUID fileId) {
        return files.findAndLockByIdAndAccountId(fileId, accountId).orElseThrow(FileNotFoundException::new);
    }
}
