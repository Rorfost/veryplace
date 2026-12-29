package com.veryplace.collections.internal.web;

import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.PlacedThing;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * One thing in a collection.
 *
 * @param placeId the place in this collection. The same thing has another one in every collection
 * @param id the ID of the thing itself, such as the ID of a note
 * @param name the title, or the first words of a note. Empty for an empty note
 * @param text more about it, or the start of a long text
 * @param url the website of a bookmark, or the address of a short link or a shared text
 * @param file only for a file
 * @param task only for a task
 */
record ThingResponse(
        UUID placeId,
        ThingKind kind,
        UUID id,
        @Schema(nullable = true) String name,
        @Schema(nullable = true) String text,
        @Schema(nullable = true) String url,
        @Schema(nullable = true) FileInfoResponse file,
        @Schema(nullable = true) TaskInfoResponse task) {

    static ThingResponse from(PlacedThing placed) {
        Thing thing = placed.thing();

        return new ThingResponse(
                placed.placeId(),
                thing.kind(),
                thing.id(),
                thing.name(),
                thing.text(),
                thing.url(),
                FileInfoResponse.from(thing.file()),
                TaskInfoResponse.from(thing.task()));
    }

    /** @param contentType such as "image/png". Only for an icon, because nobody checked it */
    record FileInfoResponse(String contentType, long sizeBytes) {

        static FileInfoResponse from(Thing.FileInfo file) {
            return file == null ? null : new FileInfoResponse(file.contentType(), file.sizeBytes());
        }
    }

    /** @param dueTime such as "09:30". Empty when the whole day counts */
    record TaskInfoResponse(
            boolean isDone,
            @Schema(nullable = true) LocalDate dueDate,
            @Schema(nullable = true, type = "string") LocalTime dueTime) {

        static TaskInfoResponse from(Thing.TaskInfo task) {
            return task == null ? null : new TaskInfoResponse(task.isDone(), task.dueDate(), task.dueTime());
        }
    }
}
