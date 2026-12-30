package com.veryplace.files.internal.service;

import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.storage.FileStorage;
import java.io.InputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.AbstractResource;

/** The content of a file that is in the storage already. Every read starts a new download. */
@RequiredArgsConstructor
class StoredContent extends AbstractResource {

    private final FileStorage storage;
    private final FileEntity file;

    @Override
    public InputStream getInputStream() {
        return storage.open(file.getStorageKey());
    }

    @Override
    public long contentLength() {
        return file.getSizeBytes();
    }

    /** Leaves out the name, because this could appear in the logs. */
    @Override
    public String getDescription() {
        return "content of file " + file.getId();
    }
}
