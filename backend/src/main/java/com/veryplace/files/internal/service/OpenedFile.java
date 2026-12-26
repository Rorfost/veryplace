package com.veryplace.files.internal.service;

import com.veryplace.files.internal.persistence.FileEntity;
import java.io.InputStream;

/**
 * A file on its way to a visitor.
 *
 * @param content comes from the storage while you read it. Always close it
 */
public record OpenedFile(String name, String contentType, long sizeBytes, InputStream content) {

    static OpenedFile from(FileEntity file, InputStream content) {
        return new OpenedFile(file.getName(), file.getContentType(), file.getSizeBytes(), content);
    }
}
