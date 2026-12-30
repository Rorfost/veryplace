package com.veryplace.files.internal.persistence;

import java.util.UUID;

/**
 * The small copy of a picture.
 *
 * @param storageKey where it is. {@code null} when we cannot make one from this file
 * @param isReady false while the content is on its way to the storage
 */
public record FilePreview(UUID id, String storageKey, long sizeBytes, boolean isReady) {

    public boolean isImpossible() {
        return storageKey == null;
    }
}
