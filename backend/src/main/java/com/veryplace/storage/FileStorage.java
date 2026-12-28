package com.veryplace.storage;

import java.io.InputStream;
import org.springframework.core.io.Resource;

/**
 * What other modules use to save, open and delete files. They never see which storage service we use.
 *
 * <p>Every file is private. All methods except {@link #isOn} can throw a {@link StorageException}.
 */
public interface FileStorage {

    /** False when no storage service is connected. Then all other methods refuse. */
    boolean isOn();

    /** Asks the service a small question, only once. Returns when it answers and accepts us. */
    void checkConnection();

    /**
     * Saves the file. When this method returns, the whole file is there. A second file with the same key replaces the
     * first one, so it is safe to try again.
     *
     * <p>This can take several seconds. Save the key in the database before, or nobody can find and delete the file
     * after a crash. Never keep a database transaction open during this call.
     *
     * <p>After an exception, a part of the file can be there. Call {@link #delete} before you forget the key.
     *
     * @param content is read again for a second try, so it must be possible to open it more than once
     * @throws UnsupportedContentException when the storage would never give this file back, such as a web page
     */
    void save(FileKey key, Resource content);

    /**
     * Gives the content exactly as it was saved. It comes from the storage service while you read it, so a big file does
     * not fill our memory. Always close it, also after an error, and never keep a database transaction open meanwhile.
     *
     * <p>Check before who may open this file. Send the content to the visitor from our own address: an address of the
     * storage service must never leave the backend.
     */
    InputStream open(FileKey key);

    /** Deletes the file for good. A file that is already gone is fine, so it is safe to try again. */
    void delete(FileKey key);
}
