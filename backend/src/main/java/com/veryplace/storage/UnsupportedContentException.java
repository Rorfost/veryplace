package com.veryplace.storage;

/** The storage service would never give this file back, for example because it is a web page. */
public class UnsupportedContentException extends StorageException {

    public UnsupportedContentException(String message) {
        super(message);
    }
}
