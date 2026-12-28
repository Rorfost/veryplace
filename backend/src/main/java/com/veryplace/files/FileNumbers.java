package com.veryplace.files;

/**
 * How many files there are, and how much of our plans the whole app uses.
 *
 * @param files what the users see, without the trash
 * @param storage the space for the content of files and profile photos, also of files in the trash
 * @param traffic uploads and downloads of files in 30 days
 */
public record FileNumbers(
        long files, long filesInTheTrash, long bytesInTheTrash, Space storage, Space traffic, Space database) {

    /** @param maxBytes what the plan of the service allows for the whole app */
    public record Space(long usedBytes, long maxBytes) {}
}
