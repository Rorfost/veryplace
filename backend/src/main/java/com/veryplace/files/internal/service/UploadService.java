package com.veryplace.files.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.files.internal.persistence.FileTraffic;
import com.veryplace.files.internal.persistence.FileTraffic.UsedBy;
import com.veryplace.files.internal.scan.VirusScanner;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageException;
import com.veryplace.storage.UnsupportedContentException;
import com.veryplace.trash.TrashTime;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

/**
 * Takes a new file. The row in the database comes first, and then the content goes to the storage. So we always know the
 * key of everything in the storage, also after a crash.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UploadService {

    /** Also counts tries that fail. High enough for a big photo album. */
    private static final RateLimit TRIES_PER_HOUR = new RateLimit("file-upload", 300, Duration.ofHours(1));

    private static final DataSize MAX_PER_DAY = DataSize.ofMegabytes(500);

    /** No upload takes this long, so an older one without its content has failed. */
    private static final Duration LONGEST_UPLOAD = Duration.ofMinutes(10);

    private static final int MAX_CONTENT_TYPE = 255;

    private final FileStorage storage;
    private final FileRepository files;
    private final FileTraffic traffic;
    private final UsedSpace usedSpace;
    private final VirusScanner scanner;
    private final UsageProperties limits;
    private final RateLimiter rateLimiter;
    private final TransactionOperations transactions;

    /** Takes seconds for a large file. Do not call it inside a transaction. */
    public FileDetails upload(UUID accountId, MultipartFile content) {
        if (!storage.isOn()) {
            throw new FilesOffException();
        }

        rateLimiter.check(TRIES_PER_HOUR, accountId.toString());

        if (content.isEmpty()) {
            throw new EmptyFileException();
        }

        if (scanner.isOn() && scanner.findsVirus(content)) {
            throw new HarmfulFileException();
        }

        FileEntity file = new FileEntity(
                accountId,
                FileKey.create(),
                FileNames.ofUpload(content.getOriginalFilename()),
                contentTypeOf(content),
                content.getSize(),
                checksumOf(content));

        transactions.executeWithoutResult(_ -> saveWithinTheLimits(file));
        sendToStorage(file, content);
        files.markAsUploaded(file.getId(), Instant.now());
        traffic.add(accountId, UsedBy.OWNER, FileDownloads.today(), file.getSizeBytes());

        return new FileDetails(file, null);
    }

    /** An upload that started before this and is not complete has failed. */
    static Instant failedBefore() {
        return Instant.now().minus(LONGEST_UPLOAD);
    }

    /** Every upload after this counts for the limit of one day. */
    static Instant oneDayAgo() {
        return Instant.now().minus(Duration.ofDays(1));
    }

    private void saveWithinTheLimits(FileEntity file) {
        // Uploads at the same moment must wait for each other. Otherwise all of them would see the same numbers.
        files.lockUploads();

        UUID owner = file.getAccountId();
        Instant failedBefore = failedBefore();
        DataSize maxPerUser = limits.maxFilesPerUser();

        if (isTooMuch(files.countUploadedBytes(owner, oneDayAgo(), failedBefore), file, MAX_PER_DAY)) {
            throw new DailyUploadLimitException();
        }

        if (maxPerUser != null
                && isTooMuch(files.countBytesOf(owner, failedBefore, TrashTime.oldestDeletion()), file, maxPerUser)) {
            throw new UserStorageFullException();
        }

        if (isTooMuch(usedSpace.countBytes(), file, limits.maxFiles())) {
            throw new StorageFullException();
        }

        files.save(file);
    }

    private static boolean isTooMuch(long usedBytes, FileEntity file, DataSize max) {
        return usedBytes + file.getSizeBytes() > max.toBytes();
    }

    private void sendToStorage(FileEntity file, MultipartFile content) {
        try {
            storage.save(file.getStorageKey(), content.getResource());
        } catch (UnsupportedContentException exception) {
            forget(file);

            throw new WebPageNotAllowedException();
        }

        // After any other error, the row stays. The content may still arrive, and only the row knows its key.
    }

    private void forget(FileEntity file) {
        try {
            storage.delete(file.getStorageKey());
            files.deleteUnfinished(file.getId());
        } catch (StorageException exception) {
            log.warn("A refused file is still in the storage, id={}: {}", file.getId(), exception.getMessage());
        }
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
