package com.veryplace.files.internal.service;

import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FilePreview;
import com.veryplace.files.internal.persistence.FileTraffic;
import com.veryplace.files.internal.persistence.FileTraffic.UsedBy;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;

/**
 * Opens the content of a file and counts the traffic, because our storage service allows only some in one month.
 *
 * <p>Many downloads at the same moment can pass a limit by a little. This is fine, because the limits are lower than what
 * the service allows.
 */
@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(UsageProperties.class)
class FileDownloads {

    /** The uploads of the owner on this day count too. */
    private static final long MAX_BYTES_PER_DAY = DataSize.ofMegabytes(500).toBytes();

    /** For all shared files of one user together. Without it, one popular file could use up everything. */
    private static final long MAX_VISITOR_BYTES_PER_DAY =
            DataSize.ofMegabytes(300).toBytes();

    /** Visitors stop a little earlier than the owners, so people still get their own files. */
    private static final double SHARE_OF_VISITORS = 0.9;

    private final FileStorage storage;
    private final FileTraffic traffic;
    private final UsageProperties limits;

    /** Do not call it inside a transaction, because the storage can take seconds. */
    OpenedFile openForOwner(FileEntity file) {
        checkStorage();

        if (isTooMuch(file.getAccountId(), file.getSizeBytes(), UsedBy.OWNER, MAX_BYTES_PER_DAY)) {
            throw new DownloadLimitException();
        }

        return open(file, UsedBy.OWNER);
    }

    /** Do not call it inside a transaction, because the storage can take seconds. */
    OpenedFile openForVisitor(FileEntity file) {
        checkForVisitor(file);

        return open(file, UsedBy.VISITORS);
    }

    /** The small copy of a picture. It has the same limits as a download, but uses much less of them. */
    byte[] readPreview(UUID ownerId, FilePreview preview, boolean isForOwner) {
        UsedBy usedBy = isForOwner ? UsedBy.OWNER : UsedBy.VISITORS;

        if (!isForOwner) {
            checkForVisitor(ownerId, preview.sizeBytes());
        } else if (isTooMuch(ownerId, preview.sizeBytes(), usedBy, MAX_BYTES_PER_DAY)) {
            throw new DownloadLimitException();
        }

        try (InputStream content = storage.open(new FileKey(preview.storageKey()))) {
            byte[] picture = content.readAllBytes();
            traffic.add(ownerId, usedBy, today(), picture.length);

            return picture;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Before the open of a link counts, so a visitor does not lose it. */
    void checkForVisitor(FileEntity file) {
        checkForVisitor(file.getAccountId(), file.getSizeBytes());
    }

    private void checkForVisitor(UUID ownerId, long sizeBytes) {
        checkStorage();

        long usedByAll = traffic.countAllBytes(firstDayOfTraffic());

        if (usedByAll + sizeBytes > limits.maxTraffic().toBytes() * SHARE_OF_VISITORS
                || isTooMuch(ownerId, sizeBytes, UsedBy.VISITORS, MAX_VISITOR_BYTES_PER_DAY)) {
            throw new DownloadLimitException();
        }
    }

    /** Traffic counts for 30 days. */
    static LocalDate firstDayOfTraffic() {
        return today().minusDays(29);
    }

    static LocalDate today() {
        return LocalDate.now(ZoneOffset.UTC);
    }

    private void checkStorage() {
        if (!storage.isOn()) {
            throw new FilesOffException();
        }
    }

    private boolean isTooMuch(UUID ownerId, long sizeBytes, UsedBy usedBy, long maxBytes) {
        return traffic.countBytes(ownerId, usedBy, today()) + sizeBytes > maxBytes;
    }

    private OpenedFile open(FileEntity file, UsedBy usedBy) {
        // First, because a download that never starts uses no traffic.
        InputStream content = storage.open(file.getStorageKey());

        try {
            traffic.add(file.getAccountId(), usedBy, today(), file.getSizeBytes());
        } catch (RuntimeException exception) {
            closeAfter(exception, content);

            throw exception;
        }

        return OpenedFile.from(file, content);
    }

    /** Otherwise the connection to the storage would stay open. */
    private static void closeAfter(RuntimeException exception, InputStream content) {
        try {
            content.close();
        } catch (IOException problem) {
            exception.addSuppressed(problem);
        }
    }
}
