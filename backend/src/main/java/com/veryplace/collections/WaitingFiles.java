package com.veryplace.collections;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.web.multipart.MultipartFile;

/**
 * Files that people sent for a collection of somebody else. They use the space of the owner, but no list and no search shows
 * them until the owner keeps them.
 */
public interface WaitingFiles {

    /**
     * Takes seconds for a large file. Do not call it inside a transaction.
     *
     * @param personId who sends the file. {@code null} without an account
     * @param afterSaving gets the file, in the transaction that saves it. When it fails, there is no file
     */
    void receive(UUID ownerId, UUID personId, MultipartFile content, Consumer<WaitingFile> afterSaving);

    /** The keys are the IDs of the files. One that does not wait any more is missing. */
    Map<UUID, WaitingFile> find(Collection<UUID> fileIds);

    /**
     * From now on, it is a file of the owner like all others.
     *
     * @return false when it does not wait any more
     */
    boolean keep(UUID ownerId, UUID fileId);

    /** Nobody can bring them back. */
    void refuse(UUID ownerId, Collection<UUID> fileIds);
}
