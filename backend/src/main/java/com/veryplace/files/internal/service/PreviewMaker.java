package com.veryplace.files.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FilePreview;
import com.veryplace.files.internal.persistence.FilePreviewRepository;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/**
 * Makes a small copy of each picture, only once. The page with many pictures then loads only the small ones, because our
 * storage service allows only some traffic.
 *
 * <p>The row in the database comes first, and then the content goes to the storage, like in {@link FileSaver}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PreviewMaker {

    private static final String UNUSED = "delete-unused-previews";

    private static final Set<String> KINDS = Set.of(MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE);

    /** Much longer than it takes to save a small picture. */
    private static final Duration TIME_TO_SAVE = Duration.ofHours(1);

    private static final int AT_ONCE = 1000;

    private final FilePreviewRepository previews;
    private final FileStorage storage;
    private final FileDownloads downloads;
    private final DueWork dueWork;

    /** One after the other, because a large picture needs a lot of our memory. */
    private final Semaphore oneAtATime = new Semaphore(1);

    static boolean canHavePreview(FileEntity file) {
        return KINDS.contains(file.getContentType());
    }

    /** Right after an upload, because the content is still here. When it fails, the first visitor makes it. */
    void makeAfterUpload(FileEntity file, Resource content) {
        if (!canHavePreview(file)) {
            return;
        }

        try {
            make(file, () -> content, Duration.ofSeconds(2));
        } catch (IOException | RuntimeException exception) {
            log.warn("No small picture of a new file, id={}: {}", file.getId(), exception.getMessage());
        }
    }

    /**
     * Makes it now for a file from before. This can take seconds, so do not call it inside a transaction.
     *
     * @return empty when we cannot make one, and when too many people wait for one right now
     */
    Optional<FilePreview> findOrMake(FileEntity file, boolean isForOwner) {
        if (!canHavePreview(file)) {
            return Optional.empty();
        }

        Optional<FilePreview> found = previews.find(file.getStorageKey());

        if (found.isEmpty()) {
            makeFromStorage(file, isForOwner);
            found = previews.find(file.getStorageKey());
        }

        return found.filter(FilePreview::isReady);
    }

    private void makeFromStorage(FileEntity file, boolean isForOwner) {
        try {
            Path copy = Files.createTempFile("veryplace-", ".tmp");

            try {
                make(file, () -> load(file, isForOwner, copy), Duration.ofSeconds(20));
            } finally {
                Files.deleteIfExists(copy);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** On our disk and not in our memory, because a file can be large and we read it two times. */
    private Resource load(FileEntity file, boolean isForOwner, Path target) throws IOException {
        OpenedFile opened = isForOwner ? downloads.openForOwner(file) : downloads.openForVisitor(file);

        try (InputStream content = opened.content()) {
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        }

        return new FileSystemResource(target);
    }

    private void make(FileEntity file, ContentSource content, Duration longestWait) throws IOException {
        if (!waitForMyTurn(longestWait)) {
            return;
        }

        try {
            // Somebody else may have made it while we waited.
            if (previews.find(file.getStorageKey()).isEmpty()) {
                save(file, SmallPictures.draw(content.open()));
            }
        } finally {
            oneAtATime.release();
        }
    }

    private void save(FileEntity file, Optional<byte[]> picture) {
        FileKey contentKey = file.getStorageKey();

        if (picture.isEmpty()) {
            previews.add(contentKey, null, 0);

            return;
        }

        FileKey key = FileKey.create();

        if (previews.add(contentKey, key, picture.get().length)) {
            storage.save(key, new ByteArrayResource(picture.get()));
            previews.markAsReady(contentKey);
        }
    }

    private boolean waitForMyTurn(Duration longestWait) {
        try {
            return oneAtATime.tryAcquire(longestWait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            return false;
        }
    }

    @BackgroundJob(UNUSED)
    void deleteUnused() {
        if (!storage.isOn()) {
            return;
        }

        dueWork.run(UNUSED, previews.findUnused(Instant.now().minus(TIME_TO_SAVE), AT_ONCE), this::delete);
    }

    private void delete(UUID previewId) {
        previews.findById(previewId).ifPresent(preview -> {
            if (!preview.isImpossible()) {
                storage.delete(new FileKey(preview.storageKey()));
            }

            previews.delete(previewId);
        });
    }

    @FunctionalInterface
    private interface ContentSource {

        Resource open() throws IOException;
    }
}
