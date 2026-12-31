package com.veryplace.files.internal.service;

import com.veryplace.common.Pictures;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.files.InvalidPictureException;
import com.veryplace.files.PartPictures;
import com.veryplace.files.SavedPicture;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.storage.FileKey;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class DefaultPartPictures implements PartPictures {

    private static final RateLimit SAVES_PER_HOUR = new RateLimit("part-picture", 200, Duration.ofHours(1));

    /** In pixels. A picture of a long page can be this high. */
    private static final int MAX_SIDE = 8192;

    /** As many as 2048 x 2048. Our website makes a larger picture smaller. */
    private static final int MAX_PIXELS = 4_194_304;

    private final FileRepository files;
    private final FileSaver saver;
    private final FileDownloads downloads;
    private final RateLimiter rateLimiter;

    @Override
    public SavedPicture save(UUID ownerId, UUID uploaderId, InputStream content, Consumer<UUID> afterSaving) {
        saver.checkStorage();
        rateLimiter.check(SAVES_PER_HOUR, uploaderId.toString());

        BufferedImage picture = Pictures.open(content, MAX_SIDE, MAX_PIXELS).orElseThrow(InvalidPictureException::new);
        byte[] copy = Pictures.drawJpeg(picture, picture.getWidth(), picture.getHeight());

        FileEntity file = new FileEntity(
                        ownerId,
                        uploaderId,
                        FileKey.create(),
                        "Picture.jpg",
                        MediaType.IMAGE_JPEG_VALUE,
                        copy.length,
                        Sha256.hash(copy))
                .asPart();

        saver.save(file, new ByteArrayResource(copy), afterSaving);

        return new SavedPicture(file.getId(), picture.getWidth(), picture.getHeight());
    }

    @Override
    public Optional<byte[]> open(UUID ownerId, UUID pictureId, UUID viewerId) {
        return files.findParts(List.of(pictureId), ownerId).stream().findFirst().map(file -> {
            OpenedFile opened =
                    ownerId.equals(viewerId) ? downloads.openForOwner(file) : downloads.openForVisitor(file);

            try (InputStream content = opened.content()) {
                // First the whole picture, which is small. Otherwise a browser could get a half and keep it.
                return content.readAllBytes();
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        });
    }

    @Override
    public Map<UUID, UUID> copy(UUID ownerId, Collection<UUID> pictureIds, UUID accountId) {
        if (pictureIds.isEmpty()) {
            return Map.of();
        }

        // Before we read them. Otherwise the content could be deleted between the two.
        files.lockUploads();

        Long free = saver.findFreeSpace(accountId);
        Map<UUID, UUID> copies = new HashMap<>();

        for (FileEntity original : files.findParts(pictureIds, ownerId)) {
            if (free != null && original.getSizeBytes() > free) {
                continue;
            }

            FileEntity copy = files.save(FileEntity.copyOf(original, accountId, accountId));
            copies.put(original.getId(), copy.getId());
            free = free == null ? null : free - original.getSizeBytes();
        }

        return copies;
    }
}
