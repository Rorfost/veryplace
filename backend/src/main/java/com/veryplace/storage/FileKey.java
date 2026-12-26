package com.veryplace.storage;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The name of a file in the storage. It is random and says nothing about the file or its owner. Save its value in the
 * database, never an address of the storage service.
 */
public record FileKey(String value) {

    private static final Pattern FORMAT = Pattern.compile("[0-9a-f]{32}");

    public FileKey {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("This is not a file key");
        }
    }

    public static FileKey create() {
        // Version 4 is completely random. Version 7, which we use for IDs, would show the time of the upload.
        return new FileKey(UUID.randomUUID().toString().replace("-", ""));
    }
}
