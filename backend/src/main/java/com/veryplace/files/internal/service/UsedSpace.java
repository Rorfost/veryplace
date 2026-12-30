package com.veryplace.files.internal.service;

import com.veryplace.files.internal.persistence.FilePreviewRepository;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.storage.StorageUsage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The space that the whole app uses in the storage service: the files of all users, their small copies, and what other modules keep. */
@Component
@RequiredArgsConstructor
class UsedSpace {

    private final FileRepository files;
    private final FilePreviewRepository previews;
    private final List<StorageUsage> otherModules;

    long countBytes() {
        long others = otherModules.stream().mapToLong(StorageUsage::countBytes).sum();

        return files.countBytes(UploadService.failedBefore()) + previews.countBytes() + others;
    }
}
