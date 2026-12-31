package com.veryplace.files.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.VisibleThings;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.Visit;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Small copies of pictures, for everybody who can open the file. */
@Service
@RequiredArgsConstructor
public class FilePreviews {

    private static final RateLimit PER_HOUR = new RateLimit("file-preview", 3000, Duration.ofHours(1));

    private final FileRepository files;
    private final PreviewMaker maker;
    private final FileDownloads downloads;
    private final AccessService access;
    private final SharedVisits visits;
    private final VisibleThings visibleThings;
    private final RateLimiter rateLimiter;

    /** Do not call it inside a transaction, because the content comes from the storage. */
    public byte[] open(UUID accountId, UUID fileId) {
        rateLimiter.check(PER_HOUR, accountId.toString());

        FileEntity file =
                access.open(accountId, files.findOfAnybody(fileId), Right.VIEW).orElseThrow(FileNotFoundException::new);

        return open(file, accountId.equals(file.getAccountId()));
    }

    /** For somebody who opened a shared collection. */
    public byte[] openForVisitor(String pictureKey, UUID fileId) {
        Visit visit = visits.checkPictures(pictureKey);

        if (visit.kind() != SharedItemKind.COLLECTION
                || !visibleThings.canVisitorsSee(visit.contentId(), ThingKind.FILE, fileId)) {
            throw new PictureNotFoundException();
        }

        return open(files.findById(fileId).orElseThrow(PictureNotFoundException::new), false);
    }

    private byte[] open(FileEntity file, boolean isForOwner) {
        return maker.findOrMake(file, isForOwner)
                .map(preview -> downloads.readPreview(file.getAccountId(), preview, isForOwner))
                .orElseThrow(PictureNotFoundException::new);
    }
}
