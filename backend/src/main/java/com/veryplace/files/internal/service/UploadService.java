package com.veryplace.files.internal.service;

import com.veryplace.collections.NewThings;
import com.veryplace.collections.ThingKind;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.scan.VirusScanner;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Takes a new file. It checks the content, and {@link FileSaver} does the rest.
 */
@Service
@RequiredArgsConstructor
public class UploadService {

    /** Also counts tries that fail. High enough for a big photo album. */
    private static final RateLimit TRIES_PER_HOUR = new RateLimit("file-upload", 300, Duration.ofHours(1));

    /** No upload takes this long, so an older one without its content has failed. */
    private static final Duration LONGEST_UPLOAD = Duration.ofMinutes(10);

    private static final int MAX_CONTENT_TYPE = 255;

    private final FileStorage storage;
    private final FileSaver saver;
    private final VirusScanner scanner;
    private final RateLimiter rateLimiter;
    private final NewThings newThings;

    /**
     * Takes seconds for a large file. Do not call it inside a transaction.
     *
     * @param collectionId a collection that gets the file at once. {@code null} for none
     */
    public FileDetails upload(UUID accountId, MultipartFile content, UUID collectionId) {
        checkStorage();
        rateLimiter.check(TRIES_PER_HOUR, accountId.toString());

        // Before the slow work, because a viewer of the collection cannot add anything.
        UUID ownerId = newThings.findOwner(accountId, collectionId);

        FileEntity file = check(ownerId, accountId, content);
        saver.save(file, content.getResource(), id -> newThings.add(accountId, collectionId, ThingKind.FILE, id));

        return new FileDetails(file, null);
    }

    void checkStorage() {
        if (!storage.isOn()) {
            throw new FilesOffException();
        }
    }

    /**
     * Reads the whole content, and refuses a harmful one.
     *
     * @return not saved yet
     */
    FileEntity check(UUID ownerId, UUID uploaderId, MultipartFile content) {
        if (content.isEmpty()) {
            throw new EmptyFileException();
        }

        if (scanner.isOn() && scanner.findsVirus(content)) {
            throw new HarmfulFileException();
        }

        return new FileEntity(
                ownerId,
                uploaderId,
                FileKey.create(),
                FileNames.ofUpload(content.getOriginalFilename()),
                contentTypeOf(content),
                content.getSize(),
                checksumOf(content));
    }

    /** An upload that started before this and is not complete has failed. */
    static Instant failedBefore() {
        return Instant.now().minus(LONGEST_UPLOAD);
    }

    /** Every upload after this counts for the limit of one day. */
    static Instant oneDayAgo() {
        return Instant.now().minus(Duration.ofDays(1));
    }

    /** The browser can send anything, so this keeps only something like "image/png". */
    private static String contentTypeOf(MultipartFile content) {
        try {
            MediaType type = MediaType.parseMediaType(content.getContentType());
            String withoutDetails = type.getType() + "/" + type.getSubtype();

            if (type.isConcrete() && withoutDetails.length() <= MAX_CONTENT_TYPE) {
                return withoutDetails;
            }
        } catch (InvalidMediaTypeException exception) {
            // The same as an unknown type.
        }

        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    private static byte[] checksumOf(MultipartFile content) {
        try (InputStream bytes = content.getInputStream()) {
            return Sha256.hash(bytes);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
