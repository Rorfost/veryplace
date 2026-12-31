package com.veryplace.files.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Copies files into the account of somebody else. The storage keeps the content only once, and {@link FileCleanup} deletes it
 * together with the last file that uses it.
 */
@Component
@RequiredArgsConstructor
class FileCopies {

    private static final RateLimit PER_HOUR = new RateLimit("file-copy", 100, Duration.ofHours(1));

    private final FileRepository files;
    private final FileSaver saver;
    private final RateLimiter rateLimiter;

    /** For a collection that both of them use. See {@link com.veryplace.collections.Things#copy}. */
    @Transactional
    public void copy(UUID accountId, UUID fileId, UUID ownerId, Consumer<UUID> afterCopy) {
        rateLimiter.check(PER_HOUR, accountId.toString());

        // Before we read the file. Otherwise its content could be deleted between the two.
        files.lockUploads();

        FileEntity original = files.findByIdAndAccountId(fileId, accountId).orElseThrow(FileNotFoundException::new);
        FileEntity copy = FileEntity.copyOf(original, ownerId, accountId);

        saver.saveCopy(copy);
        afterCopy.accept(copy.getId());
    }

    /** See {@link com.veryplace.collections.Things#save}. Leaves out the files that do not fit anymore. */
    @Transactional
    public Map<UUID, UUID> save(UUID ownerId, Collection<UUID> fileIds, UUID accountId) {
        files.lockUploads();

        Map<UUID, FileEntity> originals = files.findByAccountIdAndIdIn(ownerId, fileIds).stream()
                .collect(Collectors.toMap(FileEntity::getId, Function.identity()));
        Long free = saver.findFreeSpace(accountId);
        Map<UUID, FileEntity> copies = new HashMap<>();

        for (UUID fileId : fileIds) {
            FileEntity original = originals.get(fileId);

            if (original == null || (free != null && original.getSizeBytes() > free)) {
                continue;
            }

            copies.put(fileId, FileEntity.copyOf(original, accountId, accountId));
            free = free == null ? null : free - original.getSizeBytes();
        }

        files.saveAll(copies.values());

        return copies.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey, copy -> copy.getValue().getId()));
    }
}
