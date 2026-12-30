package com.veryplace.files.internal.service;

import com.veryplace.collections.Covers;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import com.veryplace.files.PartPictures;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** All files, and what we know about them. The traffic counts like every other download of the owner. */
@Component
@RequiredArgsConstructor
class FileExport implements ExportPart {

    private final FileService files;
    private final FileDownloads downloads;
    private final Covers covers;
    private final PartPictures pictures;

    @Override
    public void write(UUID accountId, ExportFiles export) {
        List<ExportedFile> written = ExportPages.read(
                        cursor -> files.findPage(accountId, cursor), FilePage::files, FilePage::nextCursor)
                .map(details -> write(details, export))
                .toList();

        export.addJsonList("files", written.stream());
        covers.findAllOf(accountId)
                .forEach((pictureId, collection) -> writeCover(accountId, pictureId, collection, export));
    }

    private void writeCover(UUID accountId, UUID pictureId, String collection, ExportFiles export) {
        export.addFile(
                ExportName.ofFile("covers", collection + ".jpg"),
                () -> new ByteArrayInputStream(
                        pictures.open(accountId, pictureId, accountId).orElseThrow(PictureNotFoundException::new)));
    }

    private ExportedFile write(FileDetails details, ExportFiles export) {
        FileEntity file = details.file();

        String path = export.addFile(
                        ExportName.ofFile("files", file.getName()),
                        () -> downloads.openForOwner(file).content())
                .orElse(null);

        return new ExportedFile(
                path,
                file.getName(),
                file.getContentType(),
                file.getSizeBytes(),
                file.getCreatedAt(),
                details.share() == null ? null : ExportedLink.from(details.share()));
    }

    /**
     * @param path where the file is in the export. Missing when we could not read it
     * @param name the full name, because the one in the path can be shorter
     * @param link missing when the file is private
     */
    private record ExportedFile(
            String path, String name, String contentType, long sizeBytes, Instant uploadedAt, ExportedLink link) {}

    private record ExportedLink(
            String url,
            SharedItemStatus status,
            Instant expiresAt,
            boolean hasPassword,
            Integer maxOpens,
            long openCount,
            Instant createdAt) {

        static ExportedLink from(ShareLink share) {
            SharedItem item = share.item();

            return new ExportedLink(
                    share.url(),
                    item.status(),
                    item.expiresAt(),
                    item.hasPassword(),
                    item.maxOpens(),
                    item.openCount(),
                    item.createdAt());
        }
    }
}
