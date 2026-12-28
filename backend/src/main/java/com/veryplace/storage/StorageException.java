package com.veryplace.storage;

/**
 * The storage could not do what we asked. The message never holds the name of a file, a link or a secret, so it is safe
 * to log.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message) {
        super(message);
    }
}
