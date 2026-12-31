package com.veryplace.files.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.CopyRules;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.VisibleThings;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.files.internal.persistence.AllowedDownload;
import com.veryplace.files.internal.persistence.DownloadKeys;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.SharedFile;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives shared files to visitors.
 *
 * <p>Opening the link counts as one open and gives a secret key. The browser then downloads the file with this key, like
 * every other download. When the connection breaks, it can start again without using up another open.
 */
@Service
@RequiredArgsConstructor
public class SharedFileService implements SharedFiles {

    /** Long enough to start again after a bad connection. A download that runs already does not stop. */
    private static final Duration KEY_WORKS_FOR = Duration.ofMinutes(10);

    /** A key is for one visitor. Nobody can use it as a free address for the file. */
    private static final RateLimit DOWNLOADS_PER_KEY = new RateLimit("shared-file-download", 10, KEY_WORKS_FOR);

    private static final int KEY_BYTES = 32;
    private static final StringKeyGenerator KEYS =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), KEY_BYTES);

    private final FileRepository files;
    private final DownloadKeys downloadKeys;
    private final FileDownloads downloads;
    private final SharingService sharing;
    private final VisibleThings things;
    private final CopyRules copyRules;
    private final RateLimiter rateLimiter;

    @Override
    @Transactional(readOnly = true)
    public Optional<SharedFile> find(UUID itemId) {
        return findByLink(itemId)
                .map(file -> new SharedFile(
                        file.getName(),
                        file.getContentType(),
                        file.getSizeBytes(),
                        copyRules.isAllowed(file.getAccountId(), AccessKind.FILE, file.getId())));
    }

    @Override
    @Transactional
    public void changeMainLink(UUID ownerId, UUID fileId, UUID itemId) {
        files.findAndLockByIdAndAccountId(fileId, ownerId).ifPresent(file -> file.share(itemId));
    }

    @Override
    @Transactional
    public UUID makeTurnedOffLink(UUID ownerId, UUID fileId) {
        FileEntity file = files.findAndLockByIdAndAccountId(fileId, ownerId).orElseThrow(FileNotFoundException::new);

        // The owner made one a moment ago.
        if (file.getSharedItemId() == null) {
            file.share(
                    sharing.shareTurnedOff(ownerId, SharedItemKind.FILE, fileId).id());
        }

        return file.getSharedItemId();
    }

    @Override
    @Transactional
    public String allowDownload(UUID itemId) {
        downloads.checkForVisitor(findFile(itemId));

        return createAddress(new AllowedDownload(itemId, null, null));
    }

    @Override
    @Transactional
    public String allowDownload(Visit visit, UUID fileId) {
        AllowedDownload download = new AllowedDownload(visit.itemId(), visit.contentId(), fileId);
        downloads.checkForVisitor(findFile(download));

        return createAddress(download);
    }

    private String createAddress(AllowedDownload download) {
        String key = KEYS.generateKey();
        downloadKeys.save(Sha256.hash(key), download, Instant.now().plus(KEY_WORKS_FOR));

        return "/api/v1/shared-files/" + key;
    }

    /** Do not call it inside a transaction, because the visitor may need minutes to read the content. */
    public OpenedFile open(String key) {
        byte[] keyHash = Sha256.hash(key);

        AllowedDownload download = downloadKeys.find(keyHash, Instant.now()).orElseThrow(DownloadEndedException::new);

        rateLimiter.check(DOWNLOADS_PER_KEY, HexFormat.of().formatHex(keyHash));

        // The owner may have stopped the link or deleted the file since the visitor got the key.
        sharing.checkStillOpen(download.sharedItemId());

        return downloads.openForVisitor(findFile(download));
    }

    private FileEntity findFile(AllowedDownload download) {
        if (download.fileId() == null) {
            return findFile(download.sharedItemId());
        }

        // The owner may have taken the file out of the collection, or made it private there.
        if (!things.canVisitorsSee(download.collectionId(), ThingKind.FILE, download.fileId())) {
            throw new DownloadEndedException();
        }

        return files.findById(download.fileId()).orElseThrow(DownloadEndedException::new);
    }

    /** Not in the trash, and not one that still waits for its owner. */
    private Optional<FileEntity> findByLink(UUID itemId) {
        return sharing.findThingOf(itemId).flatMap(files::findById);
    }

    private FileEntity findFile(UUID itemId) {
        return findByLink(itemId).orElseThrow(SharedItemTurnedOffException::new);
    }

    @BackgroundJob("delete-old-downloads")
    @Transactional
    public void deleteOldKeys() {
        downloadKeys.deleteExpired(Instant.now());
    }
}
