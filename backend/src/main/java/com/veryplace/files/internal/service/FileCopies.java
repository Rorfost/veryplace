package com.veryplace.files.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import java.time.Duration;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Copies a file into the account of somebody else, for a collection that both of them use. */
@Component
@RequiredArgsConstructor
class FileCopies {

    /** Each copy is a download and an upload in our storage service. */
    private static final RateLimit PER_HOUR = new RateLimit("file-copy", 100, Duration.ofHours(1));

    private final FileStorage storage;
    private final FileRepository files;
    private final FileSaver saver;
    private final RateLimiter rateLimiter;

    /** See {@link com.veryplace.collections.Things#copy}. Takes seconds. Do not call it inside a transaction. */
    void copy(UUID accountId, UUID fileId, UUID ownerId, Consumer<UUID> afterCopy) {
        if (!storage.isOn()) {
            throw new FilesOffException();
        }

        rateLimiter.check(PER_HOUR, accountId.toString());

        FileEntity original = files.findByIdAndAccountId(fileId, accountId).orElseThrow(FileNotFoundException::new);
        FileEntity copy = new FileEntity(
                ownerId,
                accountId,
                FileKey.create(),
                original.getName(),
                original.getContentType(),
                original.getSizeBytes(),
                original.getSha256());

        saver.save(copy, new StoredContent(storage, original), afterCopy);
    }
}
