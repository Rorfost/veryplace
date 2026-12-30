package com.veryplace.files.internal.service;

import com.veryplace.account.AccountDataRemover;
import com.veryplace.collections.ProgramNotAcceptedException;
import com.veryplace.collections.WaitingFile;
import com.veryplace.collections.WaitingFiles;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Files that wait until the owner of a collection keeps them. */
@Service
@RequiredArgsConstructor
public class WaitingFileService implements WaitingFiles {

    private final FileRepository files;
    private final UploadService uploads;
    private final FileSaver saver;
    private final FileDownloads downloads;
    private final SharingService sharing;

    @Override
    public void receive(UUID ownerId, UUID personId, MultipartFile content, Consumer<WaitingFile> afterSaving) {
        uploads.checkStorage();

        UUID uploaderId = personId == null ? AccountDataRemover.SOMEBODY_WHO_LEFT : personId;
        FileEntity file = uploads.check(ownerId, uploaderId, content).thatWaits();

        if (ProgramNames.isProgram(file.getName())) {
            throw new ProgramNotAcceptedException();
        }

        if (files.isBlockedForever(file.getSha256())
                || sharing.isAnyBlocked(files.findLinksWithContent(file.getSha256()))) {
            throw new FileBlockedException();
        }

        saver.save(file, content.getResource(), _ -> afterSaving.accept(describe(file)));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, WaitingFile> find(Collection<UUID> fileIds) {
        return fileIds.isEmpty()
                ? Map.of()
                : files.findWaiting(fileIds).stream()
                        .collect(Collectors.toMap(FileEntity::getId, WaitingFileService::describe));
    }

    @Override
    @Transactional
    public boolean keep(UUID ownerId, UUID fileId) {
        return files.keepWaiting(fileId, ownerId) == 1;
    }

    @Override
    @Transactional
    public void refuse(UUID ownerId, Collection<UUID> fileIds) {
        if (!fileIds.isEmpty()) {
            files.refuseWaiting(fileIds, ownerId);
        }
    }

    /** So the owner can look at the file before keeping it. */
    public OpenedFile open(UUID ownerId, UUID fileId) {
        FileEntity file = files.findWaiting(List.of(fileId)).stream()
                .filter(waiting -> waiting.getAccountId().equals(ownerId))
                .findFirst()
                .orElseThrow(FileNotFoundException::new);

        return downloads.openForOwner(file);
    }

    private static WaitingFile describe(FileEntity file) {
        return new WaitingFile(file.getId(), file.getName(), file.getContentType(), file.getSizeBytes());
    }
}
