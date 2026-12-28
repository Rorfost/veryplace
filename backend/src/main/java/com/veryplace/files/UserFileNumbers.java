package com.veryplace.files;

/**
 * How many files one user has, and what they cost us.
 *
 * @param files what the user sees, without the trash
 * @param usedBytes the space of all files, together with the trash
 * @param trafficBytes uploads and downloads in 30 days, also the downloads of visitors
 */
public record UserFileNumbers(long files, long filesInTheTrash, long usedBytes, long trafficBytes) {}
