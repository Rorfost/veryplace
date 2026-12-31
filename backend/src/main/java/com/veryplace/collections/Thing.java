package com.veryplace.collections;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * What a collection shows of one thing.
 *
 * @param name what the owner knows it by. Empty only when there is nothing to show, such as for an empty note
 * @param text more about it, or the start of a long text. Can be empty
 * @param url the website of a bookmark, or the address of a short link or a shared text. Empty for all other kinds
 * @param file only for a file
 * @param task only for a task
 */
public record Thing(ThingKind kind, UUID id, String name, String text, String url, FileInfo file, TaskInfo task) {

    /** @param contentType such as "image/png". Only for an icon, because nobody checked it */
    public record FileInfo(String contentType, long sizeBytes) {}

    /** @param dueTime empty when the whole day counts */
    public record TaskInfo(boolean isDone, LocalDate dueDate, LocalTime dueTime) {}
}
