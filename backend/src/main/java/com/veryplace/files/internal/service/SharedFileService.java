package com.veryplace.files.internal.service;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.files.internal.persistence.DownloadKeys;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.SharedFile;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.storage.FileStorage;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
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
    private final FileStorage storage;
    private final SharingService sharing;
    private final RateLimiter rateLimiter;

    @Override
    @Transactional(readOnly = true)
    public Optional<SharedFile> find(UUID itemId) {
        return files.findBySharedItemId(itemId)
                .map(file -> new SharedFile(file.getName(), file.getContentType(), file.getSizeBytes()));
    }

    @Override
    @Transactional
    public String allowDownload(UUID itemId) {
        if (!storage.isOn()) {
            throw new FilesOffException();
        }

        String key = KEYS.generateKey();
        downloadKeys.save(Sha256.hash(key), itemId, Instant.now().plus(KEY_WORKS_FOR));

        return "/api/v1/shared-files/" + key;
    }

    /** Do not call it inside a transaction, because the visitor may need minutes to read the content. */
    public OpenedFile open(String key) {
        byte[] keyHash = Sha256.hash(key);

        UUID itemId = downloadKeys.findSharedItemId(keyHash, Instant.now()).orElseThrow(DownloadEndedException::new);

        rateLimiter.check(DOWNLOADS_PER_KEY, HexFormat.of().formatHex(keyHash));

        // The owner may have stopped the link or deleted the file since the visitor got the key.
        sharing.checkStillOpen(itemId);
        FileEntity file = files.findBySharedItemId(itemId).orElseThrow(SharedItemTurnedOffException::new);

        if (!storage.isOn()) {
            throw new FilesOffException();
        }

        return OpenedFile.from(file, storage.open(file.getStorageKey()));
    }

    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    @Transactional
    public void deleteOldKeys() {
        downloadKeys.deleteExpired(Instant.now());
    }
}
